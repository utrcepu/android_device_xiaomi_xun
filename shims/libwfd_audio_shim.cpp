/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

#include <media/AudioSystem.h>

extern "C" android::status_t
_ZN7android11AudioSystem24setDeviceConnectionStateE24audio_policy_dev_state_tRKNS_5media5audio6common9AudioPortE14audio_format_t(
        audio_policy_dev_state_t state,
        const android::media::audio::common::AudioPort& port,
        audio_format_t encodedFormat) {
    return android::AudioSystem::setDeviceConnectionState(
            state, port, encodedFormat, false);
}
