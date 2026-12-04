package com.maximasoft.luminareef.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "aquariums")
data class AquariumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val substrateId: String,
    val waterId: String,
    /** JSON array of fish, see [Codec]. */
    val fishJson: String,
    /** JSON array of decor, see [Codec]. */
    val decorJson: String,
    val createdAt: Long,
    val updatedAt: Long,
    val thumbPath: String?,
)

@Entity(tableName = "unlocks")
data class UnlockEntity(
    @PrimaryKey val itemId: String,
    /** "level", "pearls", "ad", "premium", "reward" */
    val source: String,
    val unlockedAt: Long,
)

@Entity(tableName = "mixes")
data class MixEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val layersJson: String,
    val createdAt: Long,
)

@Dao
interface AquariumDao {
    @Query("SELECT * FROM aquariums ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<AquariumEntity>>

    @Query("SELECT * FROM aquariums WHERE id = :id")
    fun observe(id: Long): Flow<AquariumEntity?>

    @Query("SELECT * FROM aquariums WHERE id = :id")
    suspend fun get(id: Long): AquariumEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: AquariumEntity): Long

    @Query("DELETE FROM aquariums WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM aquariums")
    suspend fun count(): Int
}

@Dao
interface UnlockDao {
    @Query("SELECT itemId FROM unlocks")
    fun observeIds(): Flow<List<String>>

    @Upsert
    suspend fun upsert(e: UnlockEntity)

    @Query("SELECT COUNT(*) FROM unlocks WHERE itemId = :id")
    suspend fun has(id: String): Int
}

@Dao
interface MixDao {
    @Query("SELECT * FROM mixes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MixEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: MixEntity): Long

    @Query("DELETE FROM mixes WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [AquariumEntity::class, UnlockEntity::class, MixEntity::class], version = 1, exportSchema = false)
abstract class ReefDatabase : RoomDatabase() {
    abstract fun aquariums(): AquariumDao
    abstract fun unlocks(): UnlockDao
    abstract fun mixes(): MixDao
}
