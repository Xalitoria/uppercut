package mc.xalitoria.uppercut.paper.data.config

import com.charleskorn.kaml.YamlComment
import com.xalitoria.util.kotlin.parseDuration
import kotlinx.serialization.Serializable

/** Root `config.yml` model for Uppercut. */
@Serializable
data class MainConfig(
    val debug: Boolean = false,
    val language: String = "en-us",
    @YamlComment("Minimum time before the same target can be uppercut again (for example, 30s, 1m, 0s).")
    val cooldown: String = "30s",
    @YamlComment("Upward velocity applied to the target when uppercut.")
    val power: Double = 2.5,
) {
    /** Parsed cooldown length in milliseconds. */
    val cooldownMillis: Long
        get() = parseDuration("cooldown", cooldown).inWholeMilliseconds

    /** Checks that every setting holds a valid value before the configuration is applied. */
    fun validate() {
        require(language.isNotBlank()) { "language must not be blank" }
        parseDuration("cooldown", cooldown)
        require(power.isFinite() && power > 0.0) { "power must be a positive finite number, got $power" }
    }
}
