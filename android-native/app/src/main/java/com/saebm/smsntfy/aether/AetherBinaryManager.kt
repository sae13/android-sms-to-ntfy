package com.saebm.smsntfy.aether

import android.content.Context
import android.os.Build
import java.io.File
import java.io.IOException

/** Resolves the packaged Aether executable from Android's native library directory. */
class AetherBinaryManager(private val context: Context) {
    fun prepare(): File {
        if (!isSupportedPlatform(Build.VERSION.SDK_INT)) {
            throw IOException(
                "Aether requires Android ${MIN_SDK_FOR_BINARY}+; " +
                    "this device runs API ${Build.VERSION.SDK_INT}"
            )
        }
        val abi = selectAbi(Build.SUPPORTED_ABIS?.toList().orEmpty())
            ?: throw IOException("No supported Aether ABI")
        val name = libraryName(abi) ?: throw IOException("No packaged Aether binary for ABI: $abi")
        val binary = File(context.applicationInfo.nativeLibraryDir, name)
        if (!binary.isFile || binary.length() == 0L || !binary.canExecute()) {
            throw IOException("Aether executable is missing for ABI: $abi")
        }
        return binary
    }

    companion object {
        private val supportedAbis = setOf("arm64-v8a", "armeabi-v7a")

        /**
         * Aether v2.4.0 and later (currently v2.5.0) ship Android binaries that link against API 29
         * symbols, while the app itself still supports API 24. Devices below the
         * floor must fall back to the direct route instead of loading the binary.
         */
        const val MIN_SDK_FOR_BINARY = 29

        fun isSupportedPlatform(sdkInt: Int): Boolean = sdkInt >= MIN_SDK_FOR_BINARY

        fun selectAbi(abis: List<String>): String? = abis.firstOrNull { it in supportedAbis }

        fun libraryName(abi: String): String? = if (abi in supportedAbis) "libaether.so" else null
    }
}
