<div align="center">
  <img src="docs/assets/zerocore-logo.png" alt="ZEROCORE Logo" width="128" height="128" />
  <h1>ZEROCORE</h1>
  <p><strong>No-Root Linux Distro Manager &amp; Multi-Language Code Runner for Android</strong></p>
  <p>Kotlin · Jetpack Compose · Material 3 · Bundled Static PRoot · No Root · No Kernel Patch</p>
</div>

---

## What is ZEROCORE?

**ZEROCORE** is a Droidspaces-inspired Android app built with **Material 3 (Jetpack Compose)** that downloads, extracts, manages, and runs **real Linux distributions** directly on unrooted Android devices — **no root and no kernel patching required**.

It bundles statically-linked **`proot` + loader binaries** (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`) directly inside `jniLibs/` with `extractNativeLibs="true"` to comply with Android 10–15 W^X execution restrictions.

## Features

- **Linux Containers (Distros):**
  - 1-tap download & install from official verified HTTPS mirrors:
    - **Alpine Linux 3.21.10** (~3.8 MB, `apk`)
    - **Ubuntu 24.04.5 LTS** (~29.9 MB, `apt`)
  - **Custom Rootfs Support:** Install any HTTPS `.tar.gz` rootfs (Debian, Fedora, Kali, Void, etc.) or import a local `.tar.gz` archive from your device.
  - Preserves POSIX symlinks, hard links, and file permissions safely (Zip-Slip protected).
  - Shared `/workspace` bind-mount, configurable `/etc/resolv.conf` DNS, container disk usage tracking, and delete/reinstall.
- **Interactive Terminal:**
  - Live `proot` shell session inside the active distro (`--link2symlink -0`).
  - ANSI escape stripping, font-size controls, command history (`↑`/`↓`), `Ctrl+C`, `Ctrl+D`, `TAB`, quick package-manager update chips, and shell restart.
- **Code Studio (Multi-Language Runner):**
  - Run **Python, C, C++, JavaScript, TypeScript, Bash/Shell, Java, Go, Rust, PHP, Ruby, Lua, Perl, SQL (SQLite), R** **100% locally offline inside your active Linux distro**.
  - Automatic toolchain detection with 1-tap `apk add` / `apt-get install` button when a compiler or interpreter isn't installed yet.
  - Built-in sandboxed **WebView Live Preview** for **HTML / CSS / JS**.
- **Material 3 UI:**
  - Clean Jetpack Compose dark workstation palette matching the ZEROCORE logo + optional **Material You Dynamic Color** on Android 12+.

## Honest Comparison: ZEROCORE (PRoot) vs. Rooted Droidspaces (LXC)

| Capability | ZEROCORE (`proot`) | Droidspaces (LXC) |
| --- | --- | --- |
| Root required? | **No** | Yes |
| Kernel patch required? | **No** | Usually yes (4.9–5.4 backports) |
| Real Linux rootfs (`apk`/`apt`) | **Yes** | Yes |
| Speed | Near-native (ptrace overhead) | Native |
| Real `systemd` PID 1 / cgroups / `veth` | **No** (userspace translation) | Yes |

## Build

GitHub Actions (`.github/workflows/android-build.yml`) automatically:
1. Sets up JDK 17 and Android SDK 35.
2. Downloads static Android `proot` + loaders for all 4 ABIs into `app/src/main/jniLibs/`.
3. Compiles with Gradle `8.9` and uploads `zerocore-linux-debug-apk`.

See [docs/LINUX_GUIDE.md](docs/LINUX_GUIDE.md) for custom rootfs URLs and Android 12+ tips.
