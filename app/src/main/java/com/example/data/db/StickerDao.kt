package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * DAO principal para consultar y modificar stickers y packs locales.
 */
@Dao
interface StickerDao {

    @Query("SELECT * FROM stickers ORDER BY createdAt DESC")
    fun getAllStickers(): Flow<List<StickerEntity>>

    @Query("SELECT * FROM stickers WHERE id = :stickerId LIMIT 1")
    fun getStickerById(stickerId: String): Flow<StickerEntity?>

    @Query("SELECT * FROM stickers WHERE id = :stickerId LIMIT 1")
    suspend fun getStickerOnce(stickerId: String): StickerEntity?

    @Query("SELECT * FROM stickers ORDER BY createdAt DESC")
    suspend fun getAllStickersSync(): List<StickerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSticker(sticker: StickerEntity)

    @Update
    suspend fun updateSticker(sticker: StickerEntity)

    @Query("DELETE FROM stickers WHERE id = :stickerId")
    suspend fun deleteStickerById(stickerId: String)

    @Transaction
    @Query("SELECT * FROM sticker_packs ORDER BY updatedAt DESC")
    fun getAllPacksWithStickers(): Flow<List<PackWithStickers>>

    @Transaction
    @Query("SELECT * FROM sticker_packs WHERE id = :packId LIMIT 1")
    fun getPackWithStickers(packId: String): Flow<PackWithStickers?>

    @Query("SELECT * FROM sticker_packs ORDER BY updatedAt DESC")
    fun getAllPacksSync(): List<StickerPackEntity>

    @Query("SELECT * FROM sticker_packs WHERE id = :packId LIMIT 1")
    fun getPackByIdSync(packId: String): StickerPackEntity?

    @Query(
        """
        SELECT s.* FROM stickers s
        INNER JOIN pack_sticker_cross_ref c ON s.id = c.stickerId
        WHERE c.packId = :packId
        ORDER BY c.position ASC, s.createdAt ASC
        """
    )
    fun getStickersForPackSync(packId: String): List<StickerEntity>

    @Query("SELECT * FROM pack_sticker_cross_ref")
    suspend fun getAllCrossRefsSync(): List<PackStickerCrossRef>

    @Query("SELECT COUNT(*) FROM sticker_packs")
    suspend fun getPackCount(): Int

    @Query("SELECT COUNT(*) FROM pack_sticker_cross_ref WHERE packId = :packId")
    suspend fun getStickerCountInPack(packId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPack(pack: StickerPackEntity)

    @Update
    suspend fun updatePack(pack: StickerPackEntity)

    @Query("DELETE FROM sticker_packs WHERE id = :packId")
    suspend fun deletePackById(packId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(crossRef: PackStickerCrossRef)

    @Query("DELETE FROM pack_sticker_cross_ref WHERE packId = :packId AND stickerId = :stickerId")
    suspend fun removeStickerFromPack(packId: String, stickerId: String)

    @Query("DELETE FROM pack_sticker_cross_ref")
    suspend fun clearAllCrossRefs()

    @Query("DELETE FROM sticker_packs")
    suspend fun clearAllPacks()

    @Query("DELETE FROM stickers")
    suspend fun clearAllStickers()
}
