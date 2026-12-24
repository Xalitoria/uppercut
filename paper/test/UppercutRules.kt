import mc.xalitoria.uppercut.paper.data.ToggleStore
import mc.xalitoria.uppercut.paper.service.PlayerRef
import mc.xalitoria.uppercut.paper.service.ToggleArgs
import mc.xalitoria.uppercut.paper.service.UppercutService
import java.nio.file.Files
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UppercutRules {
    @Test
    fun `toggle state parser matches true, false, on, and off only`() {
        assertEquals(true, UppercutService.parseToggleState("true"))
        assertEquals(true, UppercutService.parseToggleState("ON"))
        assertEquals(false, UppercutService.parseToggleState("false"))
        assertEquals(false, UppercutService.parseToggleState("Off"))
        assertNull(UppercutService.parseToggleState("TrueGamer"))
        assertNull(UppercutService.parseToggleState("FalseSymmetry"))
    }

    @Test
    fun `toggle args parser accepts both orders and rejects invalid combinations`() {
        assertEquals(ToggleArgs(null, null), UppercutService.parseToggleArgs([]))
        assertEquals(ToggleArgs(null, true), UppercutService.parseToggleArgs(["true"]))
        assertEquals(ToggleArgs(null, false), UppercutService.parseToggleArgs(["off"]))
        assertEquals(ToggleArgs("Bob", null), UppercutService.parseToggleArgs(["Bob"]))
        assertEquals(ToggleArgs("TrueGamer", null), UppercutService.parseToggleArgs(["TrueGamer"]))
        assertEquals(ToggleArgs("Bob", false), UppercutService.parseToggleArgs(["false", "Bob"]))
        assertEquals(ToggleArgs("Bob", true), UppercutService.parseToggleArgs(["Bob", "true"]))
        assertNull(UppercutService.parseToggleArgs(["true", "false"]))
        assertNull(UppercutService.parseToggleArgs(["Alice", "Bob"]))
        assertNull(UppercutService.parseToggleArgs(["true", "Bob", "extra"]))
    }

    @Test
    fun `toggle store persists only players with persist permission and survives reload`() {
        val dir = Files.createTempDirectory("uppercut-toggles")
        val path = dir.resolve("toggled.yml")
        val invalid = mutableListOf<String>()
        val offlineId = UUID.randomUUID()
        val vipId = UUID.randomUUID()
        val basicId = UUID.randomUUID()

        Files.writeString(path, "toggled-off:\n  - $offlineId\n  - not-a-uuid\n")

        val store = ToggleStore(path, invalid::add)
        // saveSync before load must not overwrite existing data on an early disable.
        store.saveSync()
        assertTrue(offlineId.toString() in Files.readString(path))

        store.load()
        assertEquals(["not-a-uuid"], invalid)
        assertTrue(store.isDisabled(offlineId))
        assertTrue(store.isPersisted(offlineId))

        // Basic player toggles off -> in memory only, never persisted.
        val basicOff = store.apply(basicId, desiredState = false, persist = false)
        assertFalse(basicOff.enabled)
        assertFalse(basicOff.persistedChanged)
        assertTrue(store.isDisabled(basicId))
        assertFalse(store.isPersisted(basicId))

        // Explicit false when already disabled stays disabled (idempotent).
        val basicAgain = store.apply(basicId, desiredState = false, persist = false)
        assertFalse(basicAgain.enabled)
        assertTrue(store.isDisabled(basicId))

        // VIP with persist permission toggles off -> persisted and written to disk.
        val vipOff = store.apply(vipId, desiredState = false, persist = true)
        assertFalse(vipOff.enabled)
        assertTrue(vipOff.persistedChanged)
        store.saveSync()

        // Simulate restart: reload into a fresh ToggleStore.
        val restarted = ToggleStore(path)
        restarted.load()
        assertTrue(restarted.isDisabled(vipId))
        assertTrue(restarted.isDisabled(offlineId))
        assertTrue(restarted.isEnabled(basicId))

        // VIP toggles back on -> removed from memory and disk, offline player preserved.
        val vipOn = restarted.apply(vipId, desiredState = true, persist = true)
        assertTrue(vipOn.enabled)
        assertTrue(vipOn.persistedChanged)
        restarted.saveSync()

        val afterEnable = ToggleStore(path).also { it.load() }
        assertTrue(afterEnable.isEnabled(vipId))
        assertTrue(afterEnable.isDisabled(offlineId))

        // Revoking persist permission removes the player from disk on sync.
        afterEnable.apply(vipId, desiredState = false, persist = true)
        afterEnable.saveSync()
        assertTrue(afterEnable.sync(vipId, hasPersistPermission = false))
        afterEnable.saveSync()
        val afterRevoke = ToggleStore(path).also { it.load() }
        assertTrue(afterRevoke.isEnabled(vipId))
        assertTrue(afterRevoke.isDisabled(offlineId))
    }

    @Test
    fun `service enforces toggles, permissions, cooldowns, fall protection, and last players`() {
        val dir = Files.createTempDirectory("uppercut-service")
        val store = ToggleStore(dir.resolve("toggled.yml")).also { it.load() }
        val service = UppercutService(store)
        val puncher = PlayerRef(UUID.randomUUID(), "Alice")
        val target = PlayerRef(UUID.randomUUID(), "Bob")

        assertTrue(service.isPunchable(target.uuid, nowMillis = 1_000L))
        assertEquals(0L, service.remainingCooldownMillis(target.uuid, nowMillis = 1_000L))

        // Missing permission is refused.
        assertFalse(service.tryUppercut(puncher, target, puncherHasPermission = false, targetHasPermission = true, cooldownMillis = 30_000L, nowMillis = 1_000L))
        assertFalse(service.tryUppercut(puncher, target, puncherHasPermission = true, targetHasPermission = false, cooldownMillis = 30_000L, nowMillis = 1_000L))

        // Accepted uppercut sets cooldown, fall protection, and last puncher/target.
        assertTrue(service.tryUppercut(puncher, target, puncherHasPermission = true, targetHasPermission = true, cooldownMillis = 30_000L, nowMillis = 1_000L))
        assertEquals(puncher, service.lastPuncherOf(target.uuid))
        assertEquals(target, service.lastTargetOf(puncher.uuid))
        assertFalse(service.isPunchable(target.uuid, nowMillis = 15_000L))
        assertEquals(16_000L, service.remainingCooldownMillis(target.uuid, nowMillis = 15_000L))
        assertFalse(service.tryUppercut(puncher, target, puncherHasPermission = true, targetHasPermission = true, cooldownMillis = 30_000L, nowMillis = 31_000L))

        // Fall protection is consumed once.
        assertTrue(service.consumeFallProtection(target.uuid))
        assertFalse(service.consumeFallProtection(target.uuid))

        // After cooldown expires, punching works again unless toggled off.
        assertTrue(service.isPunchable(target.uuid, nowMillis = 31_001L))
        store.apply(target.uuid, desiredState = false, persist = false)
        assertFalse(service.isPunchable(target.uuid, nowMillis = 31_001L))
        assertFalse(service.tryUppercut(puncher, target, puncherHasPermission = true, targetHasPermission = true, cooldownMillis = 30_000L, nowMillis = 31_001L))

        // Reload clears cooldowns; quit clears cooldown and fall protection.
        store.apply(target.uuid, desiredState = true, persist = false)
        assertTrue(service.tryUppercut(puncher, target, puncherHasPermission = true, targetHasPermission = true, cooldownMillis = 30_000L, nowMillis = 40_000L))
        service.clearCooldowns()
        assertTrue(service.isPunchable(target.uuid, nowMillis = 40_001L))
        service.onQuit(target.uuid, hasPersistPermission = false)
        assertFalse(service.consumeFallProtection(target.uuid))
    }
}
