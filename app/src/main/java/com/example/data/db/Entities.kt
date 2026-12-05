package com.example.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Representa un sticker individual creado por el usuario junto con la ruta
 * de su audio emparejado (sistema sticker + audio emparejado).
 */
@Entity(tableName = "stickers")
data class StickerEntity(
    @PrimaryKey val id: String,
    val imagePath: String,
    val audioPath: String? = null,
    val audioDurationMs: Long = 0L,
    val caption: String = "",
    val emoji: String = "😂",
    val createdAt: Long = System.currentTimeMillis()
) {
    val hasAudio: Boolean
        get() = !audioPath.isNullOrBlank()
}

/**
 * Representa un pack de stickers compatible con el sistema oficial de WhatsApp
 * (de 3 a 30 stickers por pack, icono 96x96).
 */
@Entity(tableName = "sticker_packs")
data class StickerPackEntity(
    @PrimaryKey val id: String,
    val name: String,
    val publisher: String = "LM Produce",
    val trayImagePath: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Relación muchos-a-muchos entre packs y stickers con orden explícito.
 */
@Entity(
    tableName = "pack_sticker_cross_ref",
    primaryKeys = ["packId", "stickerId"],
    foreignKeys = [
        ForeignKey(
            entity = StickerPackEntity::class,
            parentColumns = ["id"],
            childColumns = ["packId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StickerEntity::class,
            parentColumns = ["id"],
            childColumns = ["stickerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["packId"]),
        Index(value = ["stickerId"])
    ]
)
data class PackStickerCrossRef(
    val packId: String,
    val stickerId: String,
    val position: Int = 0
)

/**
 * Proyección relacional de un pack junto con sus stickers asociados.
 */
data class PackWithStickers(
    @Embedded val pack: StickerPackEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PackStickerCrossRef::class,
            parentColumn = "packId",
            entityColumn = "stickerId"
        )
    )
    val stickers: List<StickerEntity>
)
