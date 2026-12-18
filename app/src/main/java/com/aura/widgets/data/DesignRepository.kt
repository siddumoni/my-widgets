package com.aura.widgets.data

import com.aura.widgets.core.model.DesignJson
import com.aura.widgets.core.model.DesignValidator
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.core.templates.Templates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class DesignItem(
    val design: WidgetDesign,
    val favorite: Boolean,
    val builtIn: Boolean,
    val updatedAt: Long,
    val lastUsedAt: Long,
) {
    val id get() = design.id
}

@Serializable
data class BackupEntry(val design: WidgetDesign, val favorite: Boolean = false)

@Serializable
data class Backup(val format: String = "aura-widgets-backup", val version: Int = 1, val designs: List<BackupEntry> = emptyList(), val settings: Map<String, String> = emptyMap())

class DesignRepository(private val db: AuraDb) {
    private val designs = db.designs()
    private val bindings = db.bindings()

    private fun DesignEntity.toItem(): DesignItem? = try {
        DesignItem(DesignValidator.sanitize(DesignJson.decode(json)), favorite, builtIn, updatedAt, lastUsedAt)
    } catch (_: Exception) {
        null
    }

    fun observeAll(): Flow<List<DesignItem>> = designs.observeAll().map { list -> list.mapNotNull { it.toItem() } }

    suspend fun get(id: String): DesignItem? = designs.get(id)?.toItem()

    /** Adds built-in templates that are not yet present (keeps user edits of existing ones). */
    suspend fun seedTemplates() {
        Templates.all.forEach { t ->
            designs.insertIfAbsent(
                DesignEntity(t.id, t.name, t.category, t.style, DesignJson.encode(t), builtIn = true, updatedAt = 0L),
            )
        }
    }

    suspend fun save(d: WidgetDesign, builtIn: Boolean = false, favorite: Boolean? = null): WidgetDesign {
        val clean = DesignValidator.sanitize(d)
        val prev = designs.get(clean.id)
        designs.upsert(
            DesignEntity(
                id = clean.id, name = clean.name, category = clean.category, style = clean.style,
                json = DesignJson.encode(clean),
                favorite = favorite ?: prev?.favorite ?: false,
                builtIn = builtIn,
                updatedAt = System.currentTimeMillis(),
                lastUsedAt = prev?.lastUsedAt ?: 0L,
            ),
        )
        return clean
    }

    suspend fun delete(id: String) {
        designs.delete(id)
        bindings.deleteForDesign(id)
    }

    suspend fun setFavorite(id: String, fav: Boolean) = designs.setFavorite(id, fav)
    suspend fun markUsed(id: String) = designs.markUsed(id, System.currentTimeMillis())

    suspend fun bind(appWidgetId: Int, designId: String) {
        bindings.upsert(BindingEntity(appWidgetId, designId))
        markUsed(designId)
    }

    suspend fun boundDesignId(appWidgetId: Int): String? = bindings.get(appWidgetId)?.designId
    suspend fun unbind(appWidgetId: Int) = bindings.delete(appWidgetId)
    suspend fun allBindings(): List<BindingEntity> = bindings.all()

    // ---- Backup -------------------------------------------------------------------------------

    suspend fun exportJson(settings: Map<String, String> = emptyMap()): String {
        val entries = designs.all().mapNotNull { e ->
            e.toItem()?.takeIf { !it.builtIn }?.let { BackupEntry(it.design, it.favorite) }
        }
        return Json { encodeDefaults = true; prettyPrint = true }.encodeToString(Backup(designs = entries, settings = settings))
    }

    /** Returns the number of imported designs; throws IllegalArgumentException for foreign files. */
    suspend fun importJson(text: String): Int = importFull(text).first

    suspend fun importFull(text: String): Pair<Int, Map<String, String>> {
        val b = try { DesignJson.json.decodeFromString(Backup.serializer(), text) } catch (e: Exception) {
            throw IllegalArgumentException("Not a valid Aura backup file")
        }
        require(b.format == "aura-widgets-backup") { "Not an Aura backup file" }
        b.designs.forEach { save(it.design, builtIn = false, favorite = it.favorite) }
        return b.designs.size to b.settings
    }

    suspend fun deleteAllUserData() {
        designs.clear()
        db.clearAllTables()
        seedTemplates()
    }
}
