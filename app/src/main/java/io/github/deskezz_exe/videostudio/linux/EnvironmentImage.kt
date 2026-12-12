package io.github.deskezz_exe.videostudio.linux

/**
 * The Linux system with the video tools, as published in the releases of this repository. The app knows
 * exactly which archive it works with; `environment.json` next to the archive has the values to put here.
 */
data class EnvironmentImage(
    val version: Int,
    val url: String,
    val size: Long,
    val sha256: String,
    val unpackedSize: Long,
    val entries: Int,
)

val CurrentEnvironment = EnvironmentImage(
    version = 1,
    url = "https://github.com/Deskezz-exe/old-phone-video-studio/releases/download/env-v1/environment-1-arm64.tar.gz",
    size = 611_837_192,
    sha256 = "02760d9caaf2d80d07831d6179f9df99cd37a1d36d08bce1c7b72d9c79fb5fbb",
    unpackedSize = 1_540_189_505,
    entries = 21_144,
)
