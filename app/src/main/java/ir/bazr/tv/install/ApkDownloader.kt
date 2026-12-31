package ir.bazr.tv.install

import android.content.Context
import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.domain.ApkDownloadUrlValidator
import ir.bazr.tv.domain.ProxyUrlRewriter
import ir.bazr.tv.domain.Sha256Verifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(val appId: String, val progress: Float, val receivedBytes: Long, val totalBytes: Long) : DownloadState
    data class Verifying(val appId: String) : DownloadState
    data class ReadyToInstall(val appId: String, val file: File) : DownloadState
    data class Error(val appId: String, val message: String) : DownloadState
}

class ApkDownloader(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false)
        .build(),
) {
    private val apkDir: File
        get() = File(context.cacheDir, "apks").apply { mkdirs() }

    fun getCacheSizeBytes(): Long {
        val dir = File(context.cacheDir, "apks")
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearApkCache(): Long {
        val before = getCacheSizeBytes()
        val dir = File(context.cacheDir, "apks")
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.deleteRecursively() }
        }
        return before
    }

    suspend fun downloadAndVerify(
        appId: String,
        asset: ApkAsset,
        proxyPrefix: String,
        expectedPackageName: String? = null,
        onProgress: (DownloadState) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val safeName = asset.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(apkDir, "$appId-$safeName")
        val temp = File(apkDir, "$appId-$safeName.part")

        val url = ProxyUrlRewriter.rewrite(asset.downloadUrl, proxyPrefix)
        if (!ApkDownloadUrlValidator.isAllowedDownload(asset.downloadUrl, url, proxyPrefix)) {
            throw SecurityException("خطای امنیتی: آدرس دانلود معتبر یا ایمن نیست (فقط HTTPS از GitHub Releases مجاز است).")
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "BazR-TV/0.1")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("خطای دانلود (کد ${response.code})")
                }
                val body = response.body ?: throw IOException("پاسخ خالی از سرور دریافت شد.")
                val total = body.contentLength().takeIf { it > 0 } ?: asset.sizeBytes

                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var received = 0L
                        var lastEmit = 0L
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            received += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L) {
                                lastEmit = now
                                val progress = if (total > 0) (received.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                onProgress(DownloadState.Downloading(appId, progress, received, total))
                            }
                        }
                        onProgress(DownloadState.Downloading(appId, 1f, received, total))
                    }
                }
            }
        } catch (cancel: CancellationException) {
            temp.delete()
            throw cancel
        }

        onProgress(DownloadState.Verifying(appId))
        if (!asset.sha256.isNullOrBlank()) {
            if (!Sha256Verifier.matches(temp, asset.sha256)) {
                temp.delete()
                throw SecurityException("خطای امنیتی: مقدار SHA-256 فایل دانلودشده مطابقت ندارد و نصب متوقف شد.")
            }
        }

        try {
            ApkPackageVerifier.verify(
                context = context,
                apkFile = temp,
                expectedPackageName = expectedPackageName,
            )
        } catch (sec: SecurityException) {
            temp.delete()
            throw sec
        }

        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        target
    }
}
