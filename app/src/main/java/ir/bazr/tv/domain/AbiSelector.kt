package ir.bazr.tv.domain

import ir.bazr.tv.data.model.ApkAsset

object AbiSelector {
    /**
     * Infers Android ABI from an APK filename.
     */
    fun inferAbi(filename: String): String {
        val lower = filename.lowercase()
        return when {
            lower.contains("arm64-v8a") || lower.contains("arm64") ||
                lower.contains("aarch64") || lower.contains("armv8") -> "arm64-v8a"
            lower.contains("armeabi-v7a") || lower.contains("armeabi") ||
                lower.contains("armv7") || lower.contains("arm32") -> "armeabi-v7a"
            lower.contains("x86_64") || lower.contains("x64") -> "x86_64"
            lower.contains("x86") -> "x86"
            else -> "universal"
        }
    }

    /**
     * Picks the best matching release APK asset for the device's supported ABIs.
     * Prefers non-debug, non-unsigned assets and exact ABI order over universal APKs.
     */
    fun selectBestAsset(assets: List<ApkAsset>, supportedAbis: List<String>): ApkAsset? {
        if (assets.isEmpty()) return null

        val releaseCandidates = assets.filterNot { asset ->
            val lower = asset.name.lowercase()
            lower.contains("debug") || lower.contains("unsigned")
        }
        val pool = releaseCandidates.ifEmpty { assets }

        for (abi in supportedAbis) {
            val match = pool.firstOrNull { it.abi.equals(abi, ignoreCase = true) }
            if (match != null) return match
        }

        val universal = pool.firstOrNull { it.abi.equals("universal", ignoreCase = true) }
        if (universal != null) return universal

        return pool.firstOrNull()
    }
}
