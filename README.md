# Device tree for Xiaomi Redmi Pad SE (`xun`) — LineageOS 24.0 (Android 17)

Branch `lineage-24.0` ini berisi **Base Bersih Vanilla** untuk **LineageOS 24.0 (Android 17 / `cp2a`, `CP2A.260605.016`)** berbasis firmware resmi **HyperOS 2 `OS2.0.209.0.VMUMIXM`** (kernel GKI `5.15.178`).

- Halaman rilis & panduan: **[utrcepu.github.io](https://utrcepu.github.io/)**
- Unduhan build terbaru (`r6`): **[GitHub Releases](https://github.com/utrcepu/android_device_xiaomi_xun/releases)** *(hanya build terbaru + 5 image komponennya yang di-host; build sebelumnya dicatat di [CHANGELOG.md](CHANGELOG.md))*
- Manifest lokal (1× `repo sync`, tanpa patch manual): **[utrcepu/local_manifests](https://github.com/utrcepu/local_manifests)**

> Build LineageOS 22.2 (Android 15 QPR2) disimpan lokal dan tidak diunggah ke GitHub.

## Spesifikasi Perangkat

| Komponen | Spesifikasi |
| :--- | :--- |
| **SoC** | Qualcomm Snapdragon 680 (`SM6225` / `bengal` / `khaje`) |
| **CPU / GPU** | Octa-core (4×2.4 GHz + 4×1.9 GHz Kryo 265) / Adreno 610 |
| **RAM / Storage** | 4/6/8 GB RAM + zRAM 3 GB LZ4 / 128/256 GB eMMC + microSDXC |
| **Layar** | 11.0" IPS LCD `1200 × 1920`, `30/48/50/60/90 Hz`, `240 dpi` (`sw800dp`) |
| **Baterai / Charger** | Li-Po 8000 mAh, `SC89890H` NVDC True AC Bypass |
| **Konektivitas** | Wi-Fi Only (`wcn3950`), Bluetooth (`cherokee`) |
| **Shipped Android** | Android 13 (API 33) |

## Status Base Bersih (`r6`, SELinux Enforcing)

### Terverifikasi Berjalan Normal
- **SELinux `Enforcing`**, `0` ANR, `0` system crash, `0` tombstone baru.
- **Screen Record SystemUI:** berjalan mulus pada AVC & HEVC (`1742×1088` landscape / `1088×1740` portrait), termasuk audio internal (`audio/mp4a-latm`), tersimpan lengkap & playable.
- **Boot lebih cepat:** menghapus `wait /dev/qg` (timeout `5009 ms`) dan menonaktifkan `vendor.hvdcp_opti` (tidak sesuai PMIC `nopmi_chg`/`SC89890H`).
- **XiaomiDolby:** live (`DAP_offload`, `dax-default.xml` 100% asli tanpa modifikasi).
- **Touchscreen Multi-Panel (Unified Build):** mendukung panel Tianma (`NT36532`) serta Huaxing & BOE (`FT8203`) dalam satu ROM.
- **Mode Desktop & Tablet:** RRO aktif (`max 5` jendela, `240 dpi` / `sw800dp`, `avoidGfxAccel=true`).
- **Wi-Fi Only Cleanup:** 9 APK seluler mati dan properti ODM usang sudah dibersihkan.
- **Ruang Sideload GApps (`BoardConfigReservedSize.mk`):** `product` (`1,133.3 MiB` bebas), `system_ext` (`90.4 MiB` bebas), dan `system` (`91.3 MiB` bebas) siap untuk sideload **MindTheGapps 17** (`cinnamonbun`).
- **Fitur lain:** 81 suara sistem RiceDroid, True AC Bypass (`SC89890H`), `s2idle` deep sleep, `sconfig=0`, `IDisplayConfig`/`hal_health_default` bersih dari AVC, dan `lineage.updater.uri` dinonaktifkan.

### Keterbatasan yang Diketahui
- Sensor cahaya bawaan adalah **virtual ALS (`qualcomm`)** tanpa kurva `<autoBrightness>` terkalibrasi.
- `UserAspectRatio` (`4:3` / `3:2` / `Half screen`) tidak membentuk *letterbox* pada layar rasio `16:10` sesuai rumus `minAspectRatio` AOSP.
- Build ini bersifat **Vanilla** (tanpa GApps inline; MindTheGapps `cinnamonbun` opsional).
- Fitur tambahan (`LMOFreeform`, `FossifyGallery`, `ParanoidSense`) dipisahkan untuk proyek *Lineage Tablet Enhanced* mendatang.

## Catatan Firmware, Instalasi & Disclaimer

- **Firmware sudah dibundel inline:** seluruh 15 partisi firmware A/B **`OS2.0.209.0.VMUMIXM`** (`abl`, `bluetooth`, `devcfg`, `dsp`, `featenabler`, `hyp`, `imagefv`, `keymaster`, `modem`, `qupfw`, `rpm`, `tz`, `uefisecapp`, `xbl`, `xbl_config`) sudah masuk ke dalam `payload.bin` ZIP ROM. **Tidak perlu flash firmware terpisah.** *(Pengguna MIUI 14 / HyperOS 1 yang sangat lama opsional dapat update ke HyperOS 2 bila mengalami kendala awal.)*
- **Partisi `recovery` terpisah:** `xun` memakai `BOARD_EXCLUDE_KERNEL_FROM_RECOVERY_IMAGE := true`. Instalasi pertama kali dari stock memakai:
  ```bash
  fastboot flash boot boot.img
  fastboot flash init_boot init_boot.img
  fastboot flash dtbo dtbo.img
  fastboot flash vendor_boot vendor_boot.img
  fastboot flash recovery recovery.img
  fastboot reboot recovery
  ```
  Setelah itu: **Factory reset → Format data/factory reset → Apply update → Apply from ADB → `adb sideload <file>.zip`**.
- **Disclaimer:** build *unofficial* `userdebug` (tanpa spoof Play Integrity / keybox). Risiko *data loss*, *bootloop*, atau batal garansi ditanggung pengguna. **Jangan pernah mengunci ulang (*relock*) bootloader** pada custom ROM.

## Cara Build (`1× repo sync`)

```bash
mkdir -p lineage-24.0/.repo/local_manifests && cd lineage-24.0
repo init -u https://github.com/LineageOS/android.git -b lineage-24.0 --git-lfs --depth=1
curl -fsSL https://raw.githubusercontent.com/utrcepu/local_manifests/lineage-24.0/xun.xml \
  -o .repo/local_manifests/xun.xml
repo sync -c --no-clone-bundle --no-tags --optimized-fetch --prune -j4
source build/envsetup.sh
lunch lineage_xun-cp2a-userdebug
m bacon -j6
```

## Repositori Terkait (`utrcepu`)

- Manifest lokal: [local_manifests](https://github.com/utrcepu/local_manifests)
- Kernel prebuilt: [android_device_xiaomi_xun-kernel](https://github.com/utrcepu/android_device_xiaomi_xun-kernel)
- Vendor blobs + `XiaomiDolby`: [android_vendor_xiaomi_xun](https://github.com/utrcepu/android_vendor_xiaomi_xun)
- SEPolicy Xiaomi: [android_device_xiaomi_sepolicy](https://github.com/utrcepu/android_device_xiaomi_sepolicy)
- *(Stage B opsional)* Sidebar / Floating Window: [packages_apps_LMOFreeform](https://github.com/utrcepu/packages_apps_LMOFreeform)
- 9 fork upstream terpatch (`branch: lineage-24.0-xun`), termasuk fix Screen Record di [android_frameworks_base](https://github.com/utrcepu/android_frameworks_base/tree/lineage-24.0-xun).

## Lisensi & Kredit

`Apache-2.0` — berbasis tree [Xiaomi-Redmi-Pad-SE-Resources](https://github.com/Xiaomi-Redmi-Pad-SE-Resources) & **LineageOS Project**, dengan paket audio dari **RisingTechOSS / RiceDroid**.
