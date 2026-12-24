package mc.xalitoria.uppercut.paper.data

import com.xalitoria.util.config.YamlFile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.exists

/** Serialized contents of `toggled.yml`. */
@Serializable
data class ToggleData(
    @SerialName("toggled-off")
    val toggledOff: List<String> = [],
)

/**
 * Tracks which players have disabled being uppercut, and persists the subset whose players hold
 * `uppercut.toggle.persist` to `toggled.yml` via [YamlFile]'s atomic writes.
 */
class ToggleStore(
    path: Path,
    private val onInvalidUuid: (String) -> Unit = {},
) {
    private val file = YamlFile(path, ToggleData.serializer(), ::ToggleData)
    private val lock = Any()

    @Volatile
    private var loaded = false

    private val toggledOff: MutableSet<UUID> = ConcurrentHashMap.newKeySet()
    private val persistedToggledOff: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

    /** Backing file path (`toggled.yml`). */
    val path: Path get() = file.file

    /** Returns `true` if [uuid] currently has uppercuts disabled. */
    fun isDisabled(uuid: UUID): Boolean = uuid in toggledOff

    /** Returns `true` if [uuid] currently allows being uppercut. */
    fun isEnabled(uuid: UUID): Boolean = uuid !in toggledOff

    /** Returns `true` if [uuid] is currently tracked for persistence in `toggled.yml`. */
    fun isPersisted(uuid: UUID): Boolean = uuid in persistedToggledOff

    /** Loads persisted toggled-off UUIDs from disk into memory. */
    fun load() {
        synchronized(lock) {
            persistedToggledOff.clear()
            if (file.file.exists()) {
                file.load()
                for (raw in file.data.toggledOff) {
                    val parsed = runCatching { UUID.fromString(raw) }.getOrNull()
                    if (parsed == null) {
                        onInvalidUuid(raw)
                        continue
                    }
                    persistedToggledOff.add(parsed)
                    toggledOff.add(parsed)
                }
            }
            loaded = true
        }
    }

    /**
     * Applies [desiredState] (`true` = enabled, `false` = disabled, `null` = flip) for [uuid].
     *
     * Returns whether uppercuts are now enabled and whether the persisted set changed (meaning callers should schedule
     * [saveSync]).
     */
    fun apply(uuid: UUID, desiredState: Boolean?, persist: Boolean): Update {
        val enabled = when (desiredState) {
            true -> {
                toggledOff.remove(uuid)
                true
            }
            false -> {
                toggledOff.add(uuid)
                false
            }
            null -> if (toggledOff.remove(uuid)) {
                true
            } else {
                toggledOff.add(uuid)
                false
            }
        }
        val persistedChanged = if (!enabled && persist) {
            persistedToggledOff.add(uuid)
        } else {
            persistedToggledOff.remove(uuid)
        }
        return Update(enabled = enabled, persistedChanged = persistedChanged)
    }

    /**
     * Reconciles [uuid]'s persistence membership with their current [hasPersistPermission] flag.
     *
     * Returns `true` if the persisted set changed.
     */
    fun sync(uuid: UUID, hasPersistPermission: Boolean): Boolean =
        if (uuid in toggledOff && hasPersistPermission) persistedToggledOff.add(uuid)
        else persistedToggledOff.remove(uuid)

    /** Atomically writes the current persisted UUID snapshot to `toggled.yml` if [load] has completed. */
    fun saveSync() {
        synchronized(lock) {
            if (!loaded) return
            val uuids = persistedToggledOff.map(UUID::toString).sorted()
            if (uuids.isEmpty() && !file.file.exists()) return
            file.save(ToggleData(toggledOff = uuids))
        }
    }

    /** Outcome of [apply]: the resulting toggle state and whether `toggled.yml` needs to be rewritten. */
    data class Update(
        val enabled: Boolean,
        val persistedChanged: Boolean,
    )
}
