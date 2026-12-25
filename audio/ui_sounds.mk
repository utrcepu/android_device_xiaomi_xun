#
# SPDX-FileCopyrightText: 2023-2024 The risingOS / RiceDroid Android Project
# SPDX-FileCopyrightText: 2024-2026 The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# Full RiceDroid sound pack (UI, alarms, notifications, ringtones) for Redmi Pad SE (xun).
# Inherited BEFORE vendor/lineage/config/common_full_tablet_wifionly.mk so these
# entries take precedence (first-wins) in PRODUCT_COPY_FILES without touching
# frameworks/base/data/sounds or XiaomiDolby configs.
#

XUN_AUDIO_SRC := device/xiaomi/xun/audio/ricedroid
XUN_AUDIO_DST := $(TARGET_COPY_OUT_PRODUCT)/media/audio

PRODUCT_COPY_FILES += \
    $(call find-copy-subdir-files,*,$(XUN_AUDIO_SRC)/alarms,$(XUN_AUDIO_DST)/alarms) \
    $(call find-copy-subdir-files,*,$(XUN_AUDIO_SRC)/notifications,$(XUN_AUDIO_DST)/notifications) \
    $(call find-copy-subdir-files,*,$(XUN_AUDIO_SRC)/ringtones,$(XUN_AUDIO_DST)/ringtones) \
    $(call find-copy-subdir-files,*,$(XUN_AUDIO_SRC)/ui,$(XUN_AUDIO_DST)/ui)

# Default RiceDroid tones (first-wins over common.mk defaults)
PRODUCT_PRODUCT_PROPERTIES += \
    ro.config.ringtone=23_echo_of_fate.ogg \
    ro.config.notification_sound=21_oneplus.ogg \
    ro.config.alarm_alert=11_isekai.ogg
