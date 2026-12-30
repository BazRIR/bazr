package ir.bazr.tv.install

import android.content.Context
import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.domain.ProxyUrlRewriter
import ir.bazr.tv.domain.Sha256Verifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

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
        .build(),
) {
    suspend fun downloadAndVerify(
        appId: String,
        asset: ApkAsset,
        proxyPrefix: String,
        onProgress: (DownloadState) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "apks").apply { mkdirs() }
        val safeName = asset.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(dir, "$appId-$safeName")
        val temp = File(dir, "$appId-$safeName.part")

        val url = ProxyUrlRewriter.rewrite(asset.downloadUrl, proxyPrefix)
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "BazR-TV/0.1")
            .build()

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

        if (!asset.sha256.isNullOrBlank()) {
            onProgress(DownloadState.Verifying(appId))
            if (!Sha256Verifier.matches(temp, asset.sha256)) {
                temp.delete()
                throw SecurityException("خطای امنیتی: مقدار SHA-256 فایل دانلودشده مطابقت ندارد و نصب متوقف شد.")
            }
        }

        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        target
    }
}
