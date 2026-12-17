package com.aura.widgets.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "designs")
data class DesignEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val style: String,
    val json: String,
    val favorite: Boolean = false,
    val builtIn: Boolean = false,
    val updatedAt: Long = 0,
    val lastUsedAt: Long = 0,
)

@Entity(tableName = "bindings")
data class BindingEntity(
    @PrimaryKey val appWidgetId: Int,
    val designId: String,
)

@Dao
interface DesignDao {
    @Query("SELECT * FROM designs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DesignEntity>>

    @Query("SELECT * FROM designs")
    suspend fun all(): List<DesignEntity>

    @Query("SELECT * FROM designs WHERE id = :id")
    suspend fun get(id: String): DesignEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(e: DesignEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(e: DesignEntity)

    @Query("DELETE FROM designs WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE designs SET favorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: String, fav: Boolean)

    @Query("UPDATE designs SET lastUsedAt = :t WHERE id = :id")
    suspend fun markUsed(id: String, t: Long)

    @Query("DELETE FROM designs")
    suspend fun clear()
}

@Dao
interface BindingDao {
    @Query("SELECT * FROM bindings WHERE appWidgetId = :id")
    suspend fun get(id: Int): BindingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(b: BindingEntity)

    @Query("DELETE FROM bindings WHERE appWidgetId = :id")
    suspend fun delete(id: Int)

    @Query("SELECT * FROM bindings")
    suspend fun all(): List<BindingEntity>

    @Query("DELETE FROM bindings WHERE designId = :designId")
    suspend fun deleteForDesign(designId: String)
}

@Database(entities = [DesignEntity::class, BindingEntity::class], version = 1, exportSchema = true)
abstract class AuraDb : RoomDatabase() {
    abstract fun designs(): DesignDao
    abstract fun bindings(): BindingDao
}
