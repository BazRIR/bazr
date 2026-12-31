package ir.bazr.tv.install

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

/**
 * Verifies that a downloaded APK is a valid archive, matches the expected
 * packageName (when specified by the catalog), and does not conflict with the
 * signing certificate of an already-installed version of that package.
 */
object ApkPackageVerifier {
    fun verify(
        context: Context,
        apkFile: File,
        expectedPackageName: String? = null,
    ) {
        val pm = context.packageManager
        val flags = signatureFlags()
        val archiveInfo = getArchiveInfo(pm, apkFile.absolutePath, flags)
            ?: throw SecurityException("فایل دانلودشده یک بسته APK معتبر نیست و نصب متوقف شد.")

        val actualPackage = archiveInfo.packageName.orEmpty()
        if (actualPackage.isBlank()) {
            throw SecurityException("نام پکیج فایل APK قابل شناسایی نیست و نصب متوقف شد.")
        }

        val expected = expectedPackageName?.trim().orEmpty()
        if (expected.isNotEmpty() && !actualPackage.equals(expected, ignoreCase = false)) {
            throw SecurityException(
                "خطای امنیتی: شناسه پکیج APK ($actualPackage) با مقدار کاتالوگ ($expected) مطابقت ندارد و نصب متوقف شد."
            )
        }

        val installedInfo = runCatching {
            getInstalledPackageInfo(pm, actualPackage, flags)
        }.getOrNull()

        if (installedInfo != null) {
            val archiveCerts = extractSignerSha256Set(archiveInfo)
            val installedCerts = extractSignerSha256Set(installedInfo)
            if (archiveCerts.isNotEmpty() && installedCerts.isNotEmpty() && archiveCerts.intersect(installedCerts).isEmpty()) {
                throw SecurityException(
                    "خطای امنیتی: امضای دیجیتال APK جدید با نسخه نصب‌شده مطابقت ندارد (احتمال دستکاری یا مخزن جعلی) و نصب متوقف شد."
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun signatureFlags(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
    }

    @Suppress("DEPRECATION")
    private fun getArchiveInfo(pm: PackageManager, path: String, flags: Int): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageArchiveInfo(path, flags)
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfo(pm: PackageManager, packageName: String, flags: Int): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageInfo(packageName, flags)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSignerSha256Set(info: PackageInfo): Set<String> {
        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            if (signingInfo != null) {
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                null
            }
        } else {
            info.signatures
        } ?: return emptySet()

        return rawSignatures.mapNotNull { sig ->
            runCatching {
                val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                digest.joinToString("") { "%02x".format(it) }
            }.getOrNull()
        }.toSet()
    }
}
