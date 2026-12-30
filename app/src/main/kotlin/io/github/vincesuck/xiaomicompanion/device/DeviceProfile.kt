package io.github.vincesuck.xiaomicompanion.device

/**
 * Feature flags for a Xiaomi / REDMI earbuds model. Protocol transport and
 * authentication are shared; profiles only change which settings the app
 * queries and offers in the UI.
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
    val autoAnswer: Boolean = false
)

data class DeviceProfile(
    val model: String,
    val namePattern: String,
    val features: DeviceFeatures
)

/**
 * Known earbuds profiles and best-effort matching by advertised Bluetooth
 * name. Unknown Xiaomi / REDMI devices fall back to a conservative generic
 * profile so basic battery and noise control still work.
 */
object DeviceProfiles {
    val all: List<DeviceProfile> = listOf(
        DeviceProfile(
            model = "Redmi Buds 8 Pro",
            namePattern = "REDMI Buds 8 Pro",
            features = DeviceFeatures(
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                adaptiveSound = true,
                adaptiveAnc = true,
                autoAnswer = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 8 Active",
            namePattern = "REDMI Buds 8 Active",
            features = DeviceFeatures(
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                adaptiveSound = true,
                adaptiveAnc = true,
                autoAnswer = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 8 Lite",
            namePattern = "REDMI Buds 8 Lite",
            features = DeviceFeatures(
                earDetection = false,
                equalizer = true,
                dualConnection = false,
                autoAnswer = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 6 Active",
            namePattern = "REDMI Buds 6 Active",
            features = DeviceFeatures(
                earDetection = true,
                autoAnswer = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 6",
            namePattern = "REDMI Buds 6",
            features = DeviceFeatures(
                earDetection = true,
                autoAnswer = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 6 Play",
            namePattern = "REDMI Buds 6 Play",
            features = DeviceFeatures(
                anc = false,
                transparency = false,
                gestures = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 6 Lite",
            namePattern = "REDMI Buds 6 Lite",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                earDetection = true,
                equalizer = true,
                gestures = true,
                dualConnection = false,
                adaptiveSound = false,
                adaptiveAnc = false,
                autoAnswer = false
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 5 Pro",
            namePattern = "REDMI Buds 5 Pro",
            features = DeviceFeatures(
                earDetection = true,
                equalizer = true,
                dualConnection = true,
                adaptiveSound = true,
                adaptiveAnc = true,
                autoAnswer = true
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 5",
            namePattern = "REDMI Buds 5",
            features = DeviceFeatures(
                earDetection = true,
                equalizer = true,
                dualConnection = false,
                adaptiveSound = false,
                adaptiveAnc = false,
                autoAnswer = false
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 4 Active",
            namePattern = "REDMI Buds 4 Active",
            features = DeviceFeatures(
                anc = true,
                transparency = true,
                gestures = false
            )
        ),
        DeviceProfile(
            model = "Redmi Buds 3 Pro",
            namePattern = "REDMI Buds 3 Pro",
            features = DeviceFeatures(
                earDetection = true,
                autoAnswer = true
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
