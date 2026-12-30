package io.github.vincesuck.xiaomicompanion.device

/**
 * Equalizer presets (protocol config id 0x07). Preset codes are per-model:
 * the Buds 8 family uses 21 for "Balanced", most other models use 0
 * (verified on REDMI Buds 6 Lite / 6 Play against real hardware and the
 * Xiaomi product catalogue). Unknown codes are displayed verbatim instead
 * of being mapped to a misleading label.
 */
data class EqPreset(val code: Int, val label: String)

/**
 * One custom-EQ band (protocol config id 0x37). [gain] is signed dB;
 * [frequencyHz] is reported by the earbuds (0 when unknown).
 */
data class EqBand(val index: Int, val gain: Int, val frequencyHz: Int = 0)

/** In-case / worn bitmap from config id 0x0C (bits per the Xiaomi app). */
data class CaseStatus(
    val rightInCase: Boolean,
    val leftInCase: Boolean,
    val rightWorn: Boolean,
    val leftWorn: Boolean
) {
    companion object {
        fun fromBits(value: Int): CaseStatus = CaseStatus(
            rightInCase = value and 0x01 != 0,
            leftInCase = value and 0x02 != 0,
            rightWorn = value and 0x04 != 0,
            leftWorn = value and 0x08 != 0
        )
    }
}

object EqPresets {
    const val BALANCED = 21
    const val BALANCED_STANDARD = 0
    const val TREBLE = 6
    const val BASS = 5
    const val VOICE = 1
    const val VOLUME = 7
    const val CUSTOM = 10
    const val CLASSIC = 11
    const val DECREASE_BASS = 13
    const val HARMAN_MASTER = 15

    /** Buds 8 family list (21 = Balanced), as shipped/verified on 8 Lite. */
    val buds8Family: List<EqPreset> = listOf(
        EqPreset(BALANCED, "Balanced"),
        EqPreset(TREBLE, "Treble boost"),
        EqPreset(BASS, "Bass boost"),
        EqPreset(VOICE, "Voice"),
        EqPreset(VOLUME, "Volume boost"),
        EqPreset(CUSTOM, "Custom")
    )

    /** Most models: 0 = Balanced. */
    val standard: List<EqPreset> = listOf(
        EqPreset(BALANCED_STANDARD, "Balanced"),
        EqPreset(VOICE, "Voice"),
        EqPreset(BASS, "Bass boost"),
        EqPreset(TREBLE, "Treble boost"),
        EqPreset(VOLUME, "Volume boost"),
        EqPreset(CUSTOM, "Custom")
    )

    /** REDMI Buds 6 Lite (hardware-verified preset list, no volume boost). */
    val buds6Lite: List<EqPreset> = listOf(
        EqPreset(BALANCED_STANDARD, "Balanced"),
        EqPreset(VOICE, "Voice"),
        EqPreset(BASS, "Bass boost"),
        EqPreset(TREBLE, "Treble boost"),
        EqPreset(CUSTOM, "Custom")
    )

    /** REDMI Buds 6 Play / 6 Active (catalogue list, no custom curve). */
    val noCustom: List<EqPreset> = listOf(
        EqPreset(BALANCED_STANDARD, "Balanced"),
        EqPreset(VOICE, "Voice"),
        EqPreset(BASS, "Bass boost"),
        EqPreset(TREBLE, "Treble boost"),
        EqPreset(VOLUME, "Volume boost")
    )

    /** Xiaomi Buds 5/6 flagships add Classic / Decrease bass / Harman. */
    val xiaomiFlagship: List<EqPreset> = standard + listOf(
        EqPreset(CLASSIC, "Classic"),
        EqPreset(DECREASE_BASS, "Decrease bass"),
        EqPreset(HARMAN_MASTER, "Harman Master")
    )

    /** Backwards-compatible alias for the Buds 8 family list. */
    val all: List<EqPreset> = buds8Family

    private val knownLabels: Map<Int, String> =
        (buds8Family + standard + xiaomiFlagship).associateBy({ it.code }, { it.label })

    fun label(code: Int): String =
        knownLabels[code] ?: "Preset 0x%02X".format(code)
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
    const val GAME_MODE = 7
    const val TAKE_PHOTO = 9
    const val RECORD_AUDIO = 10

    val tapActions: List<GestureAction> = listOf(
        GestureAction(PLAY_PAUSE, "Play / pause"),
        GestureAction(PREVIOUS, "Previous track"),
        GestureAction(NEXT, "Next track"),
        GestureAction(VOLUME_UP, "Volume up"),
        GestureAction(VOLUME_DOWN, "Volume down"),
        GestureAction(GAME_MODE, "Game mode"),
        GestureAction(TAKE_PHOTO, "Take photo"),
        GestureAction(NONE, "Not set")
    )

    val longPressActions: List<GestureAction> = listOf(
        GestureAction(VOICE_ASSISTANT, "Voice assistant"),
        GestureAction(NOISE_CONTROL, "Noise control"),
        GestureAction(RECORD_AUDIO, "Record audio")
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
    val effectStrengthTransparency: Int? = null,
    /** Low-latency / game mode (config 0x2F), where the model reports it. */
    val lowLatency: Boolean? = null,
    /** ASCII serial number (config 0x27), where reported. */
    val serialNumber: String? = null,
    /** Raw in-case/worn bitmap (config 0x0C); see [CaseStatus]. */
    val inCaseStatus: Int? = null,
    /** Long-press noise-cycle bitmasks (config 0x0A): bit0 Off, bit1 ANC, bit2 Transparency. */
    val longPressCycleLeft: Int? = null,
    val longPressCycleRight: Int? = null,
    /** Custom EQ bands (config 0x37), where reported by the earbuds. */
    val customEqBands: List<EqBand>? = null
) {
    /** Decoded in-case/worn state, when the earbuds reported config 0x0C. */
    val caseStatus: CaseStatus? get() = inCaseStatus?.let(CaseStatus::fromBits)
}
