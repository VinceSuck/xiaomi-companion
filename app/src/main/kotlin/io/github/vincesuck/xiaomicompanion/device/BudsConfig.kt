package io.github.vincesuck.xiaomicompanion.device

/**
 * Equalizer presets exposed by the Buds 8 family (protocol config id 0x07).
 * Older models may use different preset codes; unknown codes are displayed
 * verbatim instead of being mapped to a misleading label.
 */
data class EqPreset(val code: Int, val label: String)

/** 10-band equalizer band values (each 0-255, representing dB gain). */
data class EqBand(val index: Int, val gain: Int)

object EqPresets {
    const val BALANCED = 21
    const val TREBLE = 6
    const val BASS = 5
    const val VOICE = 1
    const val VOLUME = 7
    const val CUSTOM = 10

    val all: List<EqPreset> = listOf(
        EqPreset(BALANCED, "Balanced"),
        EqPreset(TREBLE, "Treble boost"),
        EqPreset(BASS, "Bass boost"),
        EqPreset(VOICE, "Voice"),
        EqPreset(VOLUME, "Volume boost"),
        EqPreset(CUSTOM, "Custom")
    )

    fun label(code: Int): String =
        all.firstOrNull { it.code == code }?.label ?: "Preset 0x%02X".format(code)
}

/** Gesture interaction types and action codes supported by the Buds 8 family. */
enum class GestureType(val label: String, val protocolType: Int) {
    SINGLE("Single tap", 0x04),
    DOUBLE("Double tap", 0x01),
    TRIPLE("Triple tap", 0x02),
    LONG("Long press", 0x03)
}

data class GestureAction(val code: Int, val label: String, val longPressOnly: Boolean = false)

object GestureActions {
    const val UNSET = 0xFF
    const val NONE = 8
    const val PLAY_PAUSE = 1
    const val PREVIOUS = 2
    const val NEXT = 3
    const val VOLUME_UP = 4
    const val VOLUME_DOWN = 5
    const val NOISE_CONTROL = 6
    const val VOICE_ASSISTANT = 0

    val tapActions: List<GestureAction> = listOf(
        GestureAction(PLAY_PAUSE, "Play / pause"),
        GestureAction(PREVIOUS, "Previous track"),
        GestureAction(NEXT, "Next track"),
        GestureAction(VOLUME_UP, "Volume up"),
        GestureAction(VOLUME_DOWN, "Volume down"),
        GestureAction(NONE, "Not set")
    )

    val longPressActions: List<GestureAction> = listOf(
        GestureAction(VOICE_ASSISTANT, "Voice assistant"),
        GestureAction(NOISE_CONTROL, "Noise control")
    ) + tapActions

    fun actionsFor(type: GestureType): List<GestureAction> =
        if (type == GestureType.LONG) longPressActions else tapActions

    fun label(code: Int): String {
        if (code == UNSET) return "Not set"
        return longPressActions.firstOrNull { it.code == code }?.label ?: "Action 0x%02X".format(code)
    }
}

/**
 * Per-side gesture bindings. Values are raw protocol action codes; `0xFF`
 * means the slot was not configured/reported by the earbuds.
 */
data class GestureBindings(
    val singleLeft: Int = GestureActions.UNSET,
    val singleRight: Int = GestureActions.UNSET,
    val doubleLeft: Int = GestureActions.UNSET,
    val doubleRight: Int = GestureActions.UNSET,
    val tripleLeft: Int = GestureActions.UNSET,
    val tripleRight: Int = GestureActions.UNSET,
    val longLeft: Int = GestureActions.UNSET,
    val longRight: Int = GestureActions.UNSET
) {
    fun left(type: GestureType): Int = when (type) {
        GestureType.SINGLE -> singleLeft
        GestureType.DOUBLE -> doubleLeft
        GestureType.TRIPLE -> tripleLeft
        GestureType.LONG -> longLeft
    }

    fun right(type: GestureType): Int = when (type) {
        GestureType.SINGLE -> singleRight
        GestureType.DOUBLE -> doubleRight
        GestureType.TRIPLE -> tripleRight
        GestureType.LONG -> longRight
    }

    fun with(type: GestureType, leftSide: Boolean, action: Int): GestureBindings =
        when (type) {
            GestureType.SINGLE ->
                if (leftSide) copy(singleLeft = action) else copy(singleRight = action)
            GestureType.DOUBLE ->
                if (leftSide) copy(doubleLeft = action) else copy(doubleRight = action)
            GestureType.TRIPLE ->
                if (leftSide) copy(tripleLeft = action) else copy(tripleRight = action)
            GestureType.LONG ->
                if (leftSide) copy(longLeft = action) else copy(longRight = action)
        }
}

/** Equalizer, gesture and toggle settings read from the earbuds. */
data class BudsConfig(
    val eqPreset: Int? = null,
    val gestures: GestureBindings? = null,
    val doubleConnection: Boolean? = null,
    val autoAnswer: Boolean? = null,
    val adaptiveSound: Boolean? = null,
    val adaptiveAnc: Boolean? = null,
    val customizedAnc: Boolean? = null,
    val earDetection: Boolean? = null,
    val effectStrengthAnc: Int? = null,
    val effectStrengthTransparency: Int? = null
)
