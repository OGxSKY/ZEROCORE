# ZEROCORE Linux Guide

## Official Preconfigured Distros
- **Alpine Linux 3.21.10** (`aarch64`, `armhf`, `x86_64`) — `https://dl-cdn.alpinelinux.org/alpine/v3.21/releases/...`
  - Fast startup (~3.8 MB). Example setup inside Terminal:
    ```sh
    apk update
    apk add python3 gcc g++ musl-dev nodejs git nano
    ```
- **Ubuntu 24.04.5 LTS** (`arm64`, `armhf`, `amd64`) — `https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/...`
  - Full glibc compatibility (~29.9 MB). Example setup inside Terminal:
    ```sh
    apt-get update
    apt-get install -y python3 build-essential git nano curl ca-certificates
    ```

## Installing Other Distros (Debian, Fedora, Kali, Arch, etc.)
Tap **Distros → Link icon** (for any HTTPS `.tar.gz` URL) or **Folder icon** (to import a downloaded `.tar.gz` from storage). ZEROCORE extracts symlinks, hard links, and permissions into an isolated container directory and automatically configures `/etc/resolv.conf` and `/workspace`.

## Android 12+ Phantom Process Killer
Android 12+ may kill background child processes inside `proot` if too many spawn. To disable the limit:
- **Android 14+:** Enable **Developer Options → Disable child process restrictions**.
- **ADB (Android 12/13):**
  ```sh
  adb shell settings put global settings_enable_monitor_phantom_procs false
  ```

## Known Limitations
- Because no root or kernel namespaces are used, `systemd` as PID 1, Docker daemon, kernel modules, and raw `veth` bridge networking cannot run inside `proot`.
- `tar.xz` / `tar.zst` archives are not auto-decompressed yet — use `.tar.gz` rootfs archives.
- Interactive TUI apps relying on full PTY resize signals (`vim`/`htop`) have limited behavior because `ProcessBuilder` attaches standard pipes rather than a full kernel PTY.
