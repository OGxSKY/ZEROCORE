package com.zerocore.linux.data

import android.os.Build

enum class PackageManagerType(val displayName: String, val updateCmd: String, val installPrefix: String) {
    APK("apk", "apk update", "apk add"),
    APT("apt", "apt-get update", "apt-get install -y"),
    GENERIC("sh", "echo 'Use your distro package manager'", "echo 'Install package manually:'")
}

data class DistroSpec(
    val id: String,
    val name: String,
    val version: String,
    val tagline: String,
    val approxSizeLabel: String,
    val packageManager: PackageManagerType,
    val defaultShell: String,
    val accentHex: Long,
    val urlByAbi: Map<String, String>
) {
    fun resolveUrlForDevice(): String? {
        for (abi in Build.SUPPORTED_ABIS) {
            urlByAbi[abi]?.let { return it }
        }
        return urlByAbi.values.firstOrNull()
    }
}

data class InstalledDistro(
    val id: String,
    val name: String,
    val version: String,
    val rootfsPath: String,
    val defaultShell: String,
    val packageManager: PackageManagerType,
    val installedAt: Long,
    val sizeBytes: Long,
    val sourceLabel: String
)

object DistroCatalog {
    // Verified official HTTPS rootfs tarballs (HTTP 200 confirmed).
    val builtIn: List<DistroSpec> = listOf(
        DistroSpec(
            id = "alpine-3.21",
            name = "Alpine Linux",
            version = "3.21.10",
            tagline = "Ultra-lightweight musl + BusyBox + apk. Boots in seconds and ideal for coding.",
            approxSizeLabel = "~3.8 MB",
            packageManager = PackageManagerType.APK,
            defaultShell = "/bin/sh",
            accentHex = 0xFF22D3EE,
            urlByAbi = mapOf(
                "arm64-v8a" to "https://dl-cdn.alpinelinux.org/alpine/v3.21/releases/aarch64/alpine-minirootfs-3.21.10-aarch64.tar.gz",
                "armeabi-v7a" to "https://dl-cdn.alpinelinux.org/alpine/v3.21/releases/armhf/alpine-minirootfs-3.21.10-armhf.tar.gz",
                "x86_64" to "https://dl-cdn.alpinelinux.org/alpine/v3.21/releases/x86_64/alpine-minirootfs-3.21.10-x86_64.tar.gz"
            )
        ),
        DistroSpec(
            id = "ubuntu-24.04",
            name = "Ubuntu LTS",
            version = "24.04.5",
            tagline = "Full glibc GNU/Linux userspace with apt. Broad compatibility for compilers & dev tools.",
            approxSizeLabel = "~29.9 MB",
            packageManager = PackageManagerType.APT,
            defaultShell = "/bin/bash",
            accentHex = 0xFFF97316,
            urlByAbi = mapOf(
                "arm64-v8a" to "https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.5-base-arm64.tar.gz",
                "armeabi-v7a" to "https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.5-base-armhf.tar.gz",
                "x86_64" to "https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.5-base-amd64.tar.gz"
            )
        )
    )
}
