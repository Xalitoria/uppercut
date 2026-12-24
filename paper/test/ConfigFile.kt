import com.xalitoria.util.config.YamlFile
import mc.xalitoria.uppercut.paper.data.config.MainConfig
import mc.xalitoria.uppercut.paper.data.config.MessageConfig
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ConfigFile {
    @Test
    fun `the defaults are valid`() {
        val config = MainConfig()
        config.validate()
        assertEquals("en-us", config.language)
        assertEquals(30_000L, config.cooldownMillis)
        assertEquals(2.5, config.power)
    }

    @Test
    fun `invalid cooldown, power, or blank language is refused`() {
        assertFailsWith<IllegalArgumentException> { MainConfig(language = " ").validate() }
        assertFailsWith<IllegalArgumentException> { MainConfig(cooldown = "tomorrow").validate() }
        assertFailsWith<IllegalArgumentException> { MainConfig(cooldown = "-5s").validate() }
        assertFailsWith<IllegalArgumentException> { MainConfig(power = 0.0).validate() }
        assertFailsWith<IllegalArgumentException> { MainConfig(power = -1.5).validate() }
        assertFailsWith<IllegalArgumentException> { MainConfig(power = Double.NaN).validate() }
        assertFailsWith<IllegalArgumentException> { MainConfig(power = Double.POSITIVE_INFINITY).validate() }
        MainConfig(cooldown = "0s", power = 1.0).validate()
    }

    @Test
    fun `config and language files round-trip with kebab-case keys`() {
        val dir = Files.createTempDirectory("uppercut-config")
        val configFile = YamlFile(dir.resolve("config.yml"), MainConfig.serializer(), ::MainConfig)
        configFile.loadValidated(MainConfig::validate)
        val configText = Files.readString(dir.resolve("config.yml"))
        assertTrue("cooldown:" in configText, configText)
        assertTrue("power:" in configText, configText)

        Files.writeString(dir.resolve("config.yml"), configText.replace("30s", "1m 15s").replace("2.5", "3.2"))
        val reloaded = YamlFile(dir.resolve("config.yml"), MainConfig.serializer(), ::MainConfig)
        reloaded.loadValidated(MainConfig::validate)
        assertEquals(75_000L, reloaded.data.cooldownMillis)
        assertEquals(3.2, reloaded.data.power)

        val messages = YamlFile(dir.resolve("en-us.yml"), MessageConfig.serializer(), ::MessageConfig)
        messages.load()
        val messageText = Files.readString(dir.resolve("en-us.yml"))
        assertTrue("self-enabled:" in messageText, messageText)
        assertTrue("other-disabled:" in messageText, messageText)
        assertTrue("player-not-online:" in messageText, messageText)
        assertTrue("selfEnabled:" !in messageText, messageText)
    }
}
