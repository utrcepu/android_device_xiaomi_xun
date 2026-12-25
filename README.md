# Device tree for Xiaomi Redmi Pad SE (`xun`) — LineageOS 24.0 (Android 17)

Branch `lineage-24.0` ini disiapkan khusus untuk **LineageOS 24.0 (Android 17 / `cp2a`)** berbasis firmware **HyperOS 2 `OS2.0.209.0.VMUMIXM`** (kernel GKI `5.15.178`).

> Build LineageOS 22.2 (Android 15 QPR2) disimpan lokal dan tidak diunggah ke GitHub.

## Spesifikasi Perangkat

| Komponen | Spesifikasi |
| :--- | :--- |
| **SoC** | Qualcomm Snapdragon 680 (`SM6225` / `bengal` / `khaje`) |
| **CPU** | Octa-core (4×2.4 GHz Kryo 265 Gold & 4×1.9 GHz Kryo 265 Silver) |
| **GPU** | Adreno 610 |
| **RAM / Storage** | 4/6/8 GB RAM + zRAM 3 GB LZ4 / 128/256 GB eMMC + microSDXC |
| **Layar** | 11.0" IPS LCD `1200 × 1920`, `30/48/50/60/90 Hz`, `240 dpi` (`sw800dp`) |
| **Baterai / Charger** | Li-Po 8000 mAh, `SC89890H` NVDC True AC Bypass |
| **Konektivitas** | Wi-Fi Only (`wcn3950`), Bluetooth (`cherokee`) |
| **Shipped Android** | Android 13 (API 33) |

## Penyesuaian Stage A (Vanilla Bring-up `lineage-24.0`)

- Tanpa `prebuilt/` APK besar (`Chromium`/`Gboard`/`FossifyGallery`) agar repo ringan (`~21 MB`).
- Tanpa inline `vendor/gapps` (Vanilla; MindTheGapps `cinnamonbun` opsional di `local_manifests`).
- `BoardConfig.mk` mengarah langsung ke `device/qcom/sepolicy_vndr/sm6225/SEPolicy.mk`.
- `fastbootd` bawaan LineageOS 24.0 (tidak dideklarasikan ganda).
- `LMOFreeform` & `ParanoidSense` dinonaktifkan sementara untuk Stage A (siap diaktifkan pada Stage B setelah adaptasi API Android 17).
- Mempertahankan: paket 81 suara sistem **RiceDroid**, tuning `XiaomiDolby` utuh, True AC Bypass (`SC89890H`), kalibrasi sentuh & GPT microSD recovery (`ROTATION_RIGHT`), `240 dpi`, `WorkDuration` VSync, `sconfig=0`, dan tuning WALT/zRAM.

## Repositori Terkait (`utrcepu`, branch `lineage-24.0`)

- Manifest lokal: `https://github.com/utrcepu/local_manifests`
- Kernel prebuilt: `https://github.com/utrcepu/android_device_xiaomi_xun-kernel`
- Vendor blobs + firmware + `XiaomiDolby`: `https://github.com/utrcepu/android_vendor_xiaomi_xun`
- SEPolicy Xiaomi: `https://github.com/utrcepu/android_device_xiaomi_sepolicy`
- *(Stage B opsional)* Sidebar / Floating Window: `https://github.com/utrcepu/packages_apps_LMOFreeform`

## Lisensi & Kredit

`Apache-2.0` — berbasis tree `Xiaomi-Redmi-Pad-SE-Resources` & **LineageOS Project**, dengan paket audio dari **RisingTechOSS / RiceDroid**.
