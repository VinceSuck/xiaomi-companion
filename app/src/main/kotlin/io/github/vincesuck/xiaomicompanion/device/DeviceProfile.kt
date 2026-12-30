package io.github.vincesuck.xiaomicompanion.device

/**
 * Feature flags for a Xiaomi / REDMI earbuds model. Protocol transport and
 * authentication are shared; profiles only change which settings the app
 * queries and offers in the UI.
 *
 * Profile data sources (2026-12 research, see docs/PROTOCOL.md):
 * - Gadgetbridge device pages (hardware-tested feature lists)
 * - Xiaomi official FAQ/specs (ANC presence is explicitly "No" for
 *   REDMI Buds 4 Active, 6 Active and 8 Active)
 * - Komimi / redmi-buds-linux hardware-verified protocol notes (6 Lite/Play)
 * - PairFree model research (inferred rows; used only where corroborated)
 *
 * `anc = false` must be set explicitly for no-ANC models: the NOISE CONTROL
 * card is hidden for them instead of sending commands the firmware ignores.
 */
data class DeviceFeatures(
    val anc: Boolean = true,
    val transparency: Boolean = true,
    val earDetection: Boolean = false,
    val equalizer: Boolean = false,
    val gestures: Boolean = true,
    val dualConnection: Boolean = false,
    val adaptiveSound: Boolean = false,
    val adaptiveAnc: Boolean = false,
    val autoAnswer: Boolean = false,
    /** Ringing via config 0x09 ("find my earbuds"). Harmless where ignored. */
    val findEarbuds: Boolean = true,
    /** Low-latency / game mode toggle (config 0x2F). */
    val lowLatency: Boolean = false,
    /** Custom EQ curve read/write (config 0x37). */
    val customEq: Boolean = false,
    val eqPresets: List<EqPreset> = EqPresets.standard
)

data class DeviceProfile(
    val model: String,
    val namePattern: String,
    val features: DeviceFeatures
)

/** Flagship feature set shared by several ANC models (Gadgetbridge-verified on 5 Pro/6/6 Pro). */
private fun flagshipFeatures(
    eqPresets: List<EqPreset> = EqPresets.standard,
    customEq: Boolean = true
) = DeviceFeatures(
    anc = true,
    transparency = true,
    earDetection = true,
    equalizer = true,
    dualConnection = true,
    adaptiveSound = true,
    adaptiveAnc = true,
    autoAnswer = true,
    findEarbuds = true,
    lowLatency = true,
    customEq = customEq,
    eqPresets = eqPresets
)

/**
 * Known earbuds profiles and best-effort matching by advertised Bluetooth
 * name. Unknown Xiaomi / REDMI devices fall back to a generic profile so
 * basic battery and noise control still work.
 */
object DeviceProfiles {
    val all: List<DeviceProfile> = listOf(
        DeviceProfile(
            model = "Redmi Buds 8 Pro",
            namePattern = "REDMI Buds 8 Pro",
            features = flagshipFeatures(eqPresets = EqPresets.buds8Family)
        ),
        DeviceProfile(
            model = "Redmi Buds 8 Active",
            namePattern = "REDMI Buds 8 Active",
            // Official Xiaomi FAQ: no ANC hardware. Gadgetbridge-verified:
            // touch controls, dual connection, EQ presets + custom curve, find.
            features = DeviceFeatures(
                anc = false,
                transparency = false,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true,
                customEq = true,
                eqPresets = EqPresets.buds8Family
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 8 Lite",
            namePattern = "REDMI Buds 8 Lite",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                equalizer = true,
                autoAnswer = true,
                findEarbuds = true,
                lowLatency = true,
                customEq = true,
                eqPresets = EqPresets.buds8Family
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 8",
            namePattern = "REDMI Buds 8",
            // Plain 8: 50 dB ANC (official specs), dual connection.
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                adaptiveSound = true,
                findEarbuds = true,
                lowLatency = true,
                customEq = true,
                eqPresets = EqPresets.buds8Family
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 6 Pro",
            namePattern = "REDMI Buds 6 Pro",
            features = flagshipFeatures()
        ),
        DeviceProfile(
            model = "Redmi Buds 6 Active",
            namePattern = "REDMI Buds 6 Active",
            // Official Xiaomi FAQ: semi-in-ear, no noise cancellation.
            // Gadgetbridge-verified: touch controls, EQ presets, find.
            features = DeviceFeatures(
                anc = false,
                transparency = false,
                equalizer = true,
                findEarbuds = true,
                lowLatency = true,
                eqPresets = EqPresets.noCustom
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 6",
            namePattern = "REDMI Buds 6",
            // Gadgetbridge: same feature set as 5 Pro.
            features = flagshipFeatures()
        ),
        DeviceProfile(
            model = "Redmi Buds 6 Play",
            namePattern = "REDMI Buds 6 Play",
            // No ANC hardware; EQ presets + gestures + find + low latency
            // verified on real hardware (redmi-buds-linux). Custom EQ ignored.
            features = DeviceFeatures(
                anc = false,
                transparency = false,
                equalizer = true,
                findEarbuds = true,
                lowLatency = true,
                eqPresets = EqPresets.noCustom
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 6 Lite",
            namePattern = "REDMI Buds 6 Lite",
            // Hardware-verified (Komimi/Gadgetbridge): ANC + levels, gestures,
            // 10-band custom EQ, find; presets 0/1/5/6/10 only.
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                gestures = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true,
                customEq = true,
                eqPresets = EqPresets.buds6Lite
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 5 Pro Gaming",
            namePattern = "REDMI Buds 5 Pro Gaming",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                autoAnswer = true,
                findEarbuds = true,
                lowLatency = true,
                customEq = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 5 Pro",
            namePattern = "REDMI Buds 5 Pro",
            features = flagshipFeatures()
        ),
        DeviceProfile(
            model = "Redmi Buds 5",
            namePattern = "REDMI Buds 5",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                autoAnswer = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 4 Pro",
            namePattern = "REDMI Buds 4 Pro",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 4 Active",
            namePattern = "REDMI Buds 4 Active",
            // Official Xiaomi FAQ Q6: "Do earbuds have noise cancellation? No."
            // Gadgetbridge supports connection/firmware/battery only, so EQ
            // and gestures stay off until hardware reports confirm them.
            features = DeviceFeatures(
                anc = false,
                transparency = false,
                gestures = false
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 4 Lite",
            namePattern = "REDMI Buds 4 Lite",
            features = DeviceFeatures(
                anc = false,
                transparency = false
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 4",
            namePattern = "REDMI Buds 4",
            // 35 dB ANC with 3 levels (official specs).
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 3 Pro",
            namePattern = "REDMI Buds 3 Pro",
            // Gadgetbridge-verified feature list.
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                autoAnswer = true,
                findEarbuds = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 3 Lite",
            namePattern = "REDMI Buds 3 Lite",
            features = DeviceFeatures(
                anc = false,
                transparency = false
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 3",
            namePattern = "REDMI Buds 3",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                equalizer = true,
                findEarbuds = true
            )
        ),
        DeviceProfile(
            model = "Xiaomi Buds 6 Pro",
            namePattern = "Xiaomi Buds 6 Pro",
            features = flagshipFeatures(eqPresets = EqPresets.xiaomiFlagship)
        ),
        DeviceProfile(
            model = "Xiaomi Buds 6",
            namePattern = "Xiaomi Buds 6",
            features = flagshipFeatures(eqPresets = EqPresets.xiaomiFlagship)
        ),
        DeviceProfile(
            model = "Xiaomi Buds 5 Pro",
            namePattern = "Xiaomi Buds 5 Pro",
            features = flagshipFeatures(eqPresets = EqPresets.xiaomiFlagship)
        ),
        DeviceProfile(
            model = "Xiaomi Buds 5",
            namePattern = "Xiaomi Buds 5",
            features = flagshipFeatures(
                eqPresets = EqPresets.xiaomiFlagship,
                customEq = true
            ).copy(adaptiveAnc = false)
        ),
        DeviceProfile(
            model = "Xiaomi Buds 4 Pro",
            namePattern = "Xiaomi Buds 4 Pro",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "Xiaomi Buds 4",
            namePattern = "Xiaomi Buds 4",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "Xiaomi Buds 3T Pro",
            namePattern = "Xiaomi Buds 3T Pro",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "Xiaomi Buds 3 Pro",
            namePattern = "Xiaomi Buds 3 Pro",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "Xiaomi Buds 3",
            namePattern = "Xiaomi Buds 3",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "Xiaomi OpenWear Stereo",
            namePattern = "Xiaomi OpenWear Stereo",
            // Open-ear: no ANC/transparency hardware.
            features = DeviceFeatures(
                anc = false,
                transparency = false,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "POCO Buds Pro",
            namePattern = "POCO Buds Pro",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                findEarbuds = true,
                lowLatency = true
            )
        ),
        DeviceProfile(
            model = "POCO Pods",
            namePattern = "POCO Pods",
            features = DeviceFeatures(
                anc = false,
                transparency = false
            )
        )
    )

    val generic = DeviceProfile(
        model = "Xiaomi / REDMI earbuds",
        namePattern = "",
        features = DeviceFeatures()
    )

    /** Matches the longest known pattern, preferring specific models over families. */
    fun match(deviceName: String?): DeviceProfile {
        val name = deviceName?.trim().orEmpty()
        if (name.isEmpty()) return generic
        return all
            .filter { name.contains(it.namePattern, ignoreCase = true) }
            .maxByOrNull { it.namePattern.length }
            ?: generic
    }
}
