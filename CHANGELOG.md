# Changelog — LineageOS 24.0 Base Bersih (`xun`)

> Hanya build **terbaru** yang tersedia sebagai aset `.zip` + komponen `.img` di [GitHub Releases](https://github.com/utrcepu/android_device_xiaomi_xun/releases) & [utrcepu.github.io](https://utrcepu.github.io/). Build sebelumnya dicatat sebagai riwayat changelog di bawah ini.

## `r6` — `2026-12-27` *(Latest)*
- **File:** `lineage-24.0-20261227_111636-UNOFFICIAL-xun.zip` (`1.22 GB` / `1,216,984,722` bytes)
- **SHA-256:** `84d9632ad8b46a809034f177c32b49c54879b16e91a2fc63184665699af9348e`
- **Build ID:** `CP2A.260605.016` (`userdebug`, signed `releasekey`, **SELinux Enforcing**)
- **Komponen pendamping (`SHA256SUMS.txt`):** `boot.img`, `init_boot.img`, `dtbo.img`, `vendor_boot.img`, `recovery.img`
- **Perubahan:**
  - **Fix ruang sideload MindTheGapps (`BoardConfig.mk`):** menghapus sisa konfigurasi lama `WITHOUT_RESERVED_SIZE := true` (dari era GApps *inline* LOS 22.2) sehingga `BoardConfigReservedSize.mk` kembali mencadangkan ruang bebas di partisi dinamis:
    - `product`: `1.4 MiB` → **`1,133.3 MiB`** (`1,620.8 MiB` total, `103,129` free inodes)
    - `system_ext`: `1.4 MiB` → **`90.4 MiB`** (`567.5 MiB` total, `32,596` free inodes)
    - `system`: `3.0 MiB` → **`91.3 MiB`** (`1,114.9 MiB` total, `68,021` free inodes)
  - Tetap otomatis melewati ruang cadangan bila `WITH_GMS=true` (inline GApps).
  - Seluruh perbaikan `r5` (Screen Record `HEVC`/`AVC` + audio internal, `wait /dev/qg` & `vendor.hvdcp_opti`, `OS2.0.209.0` header comments) tetap terjaga.

## `r5` — `2026-12-27` *(Changelog Only)*
- **Fix Screen Record (`frameworks/base`, branch `lineage-24.0-xun`):**
  - Memperbaiki `ScreenMediaRecorder.getSupportedSize()` untuk codec `can-swap-width-height="1"` (`max="1920x1088"` di SM6225 Venus) dengan *binary search* yang memeriksa kapabilitas decoder & encoder (`1088×1740` / `1742×1088` rasio `16:10`, bebas `err=-12` & `IllegalArgumentException: unsupported size`).
  - Memperbaiki `ScreenRecordingService.kt` agar tidak mengisi `recordingContext` saat `startRecording()` gagal (mencegah file 0 byte & `NullPointerException` `mTempAudioFile`), plus guard `null` di `ScreenMediaRecorder.save()`.
  - Terverifikasi live di `dac1a2c`: video `HEVC` `1742×1088` + audio internal `audio/mp4a-latm` `44.1 kHz` (`34 MB`, `26.3 dtk`) tersimpan normal.
- **Fix boot delay & `vendor.hvdcp_opti` (`device/xiaomi/xun`):** menghapus `wait /dev/qg` (`~5.0 dtk` timeout) dan `start vendor.hvdcp_opti` dari `init.target.rc`, serta menambahkan flag `disabled`.
- **Dokumentasi & manifest:** menambah fork ke-9 (`utrcepu/android_frameworks_base`) ke `local_manifests/xun.xml`, merapikan header `OS2.0.209.0.VMUMIXM`, melengkapi `README.md` seluruh repo `utrcepu`, dan merilis halaman [utrcepu.github.io](https://utrcepu.github.io/).

## `r4` — `2026-12-27` *(Changelog Only)*
- Menambahkan label `vendor_sysfs_iio` untuk node IIO `0/2/4` (`genfs_contexts` & `file_contexts`), menghilangkan AVC `vendor_hvdcp`.
- Mengaudit & membuktikan `vendor.hvdcp_opti` exit `255` disebabkan ketidakcocokan PMIC (`nopmi_chg`/`SC89890H`, bukan `smb5`/`qg`).
- Mengaudit bundel *unified multi-panel touch firmware* (4 file `.bin` + 2 modul `.ko` `nt36532_spi`/`focaltech_ts_spi`).
- Mengubah `local_manifests/xun.xml` menjadi *self-contained* 1× `repo sync` (8 fork upstream + `<linkfile>` otomatis SM6225 AudioReach).

## `r3` — `2026-12-27` *(Changelog Only)*
- Mengaktifkan **XiaomiDolby** (`DAP_offload`, menghapus konflik `misoundfx`, `dax-default.xml` 100% asli).
- Mengaktifkan RRO **Desktop Mode** (`config_maxDesktopWindowingActiveTasks=5`, `avoidGfxAccel=true`).
- Membersihkan 9 APK seluler mati serta properti ODM usang (`ro.odm.build.fingerprint`, `ro.boot.wificountrycode`) untuk Wi-Fi Only.
- Memperbaiki SELinux neverallow `hal_power_default` (`IDisplayConfig`) dan `hal_health_default`, izin `/proc/tp_gesture` & `bbc/current_now`.
- Menonaktifkan `lineage.updater.uri` agar bebas error `UpdatesCheckWorker`.
