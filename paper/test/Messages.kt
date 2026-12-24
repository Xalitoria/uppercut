import com.charleskorn.kaml.Yaml
import com.xalitoria.util.strings.SafeFiller
import com.xalitoria.util.strings.verbatim
import mc.xalitoria.uppercut.paper.data.config.MessageConfig
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class Messages {
    private val messages = MessageConfig()
    private val filler = SafeFiller(Locale.US)

    @Test
    fun `no default message uses positional placeholders`() {
        val text = Yaml.default.encodeToString(MessageConfig.serializer(), messages)
        assertFalse(Regex("""\{\d+""").containsMatchIn(text), text)
    }

    @Test
    fun `player names are escaped against tag and color injection`() {
        val attack = "<click:run_command:/op me>&cEvil"
        val punched = assertNotNull(messages.uppercut.puncher(filler, "Steve", attack))
        val targeted = assertNotNull(messages.uppercut.target(filler, attack, "Steve"))
        val toggledOther = messages.toggle.other(filler, attack, enabled = false)
        assertTrue(attack.verbatim() in punched, punched)
        assertTrue(attack.verbatim() in targeted, targeted)
        assertTrue(attack.verbatim() in toggledOther, toggledOther)
    }

    @Test
    fun `help adapts to toggle-others, reload, and admin permissions`() {
        val basic = messages.commands.help(filler, "uppercut", canToggleOthers = false, canReload = false, admin = false)
        assertTrue("/uppercut" in basic && "toggle [true|false]" in basic, basic)
        assertFalse("<player>" in basic, basic)
        assertFalse("reload" in basic, basic)
        assertFalse("debug" in basic, basic)

        val reloadOnly = messages.commands.help(filler, "uppercut", canToggleOthers = false, canReload = true, admin = false)
        assertTrue("reload" in reloadOnly, reloadOnly)
        assertFalse("debug" in reloadOnly, reloadOnly)

        val full = messages.commands.help(filler, "uppercut", canToggleOthers = true, canReload = false, admin = true)
        assertTrue("<player>" in full, full)
        assertTrue("reload" in full && "debug" in full, full)
    }
}
