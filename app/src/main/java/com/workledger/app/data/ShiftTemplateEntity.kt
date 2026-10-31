package com.workledger.app.data

import androidx.room.Entity
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftTemplate

@Entity(
    tableName = "shift_templates",
    primaryKeys = ["profileId", "id"],
)
data class ShiftTemplateEntity(
    val profileId: String = "default",
    val id: String,
    val name: String,
    val shortLabel: String,
    val colorKey: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val breakMinutes: Int,
    val timeRoundingMinutes: Int,
    val builtIn: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

fun ShiftTemplateEntity.toDomain(): ShiftTemplate {
    return ShiftTemplate(
        id = id,
        profileId = profileId,
        name = name,
        shortLabel = shortLabel,
        colorKey = ShiftColorKey.values().firstOrNull { it.name == colorKey }
            ?: ShiftColorKey.BLUE,
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        breakMinutes = breakMinutes,
        timeRoundingMinutes = timeRoundingMinutes,
        builtIn = builtIn,
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun ShiftTemplate.toEntity(): ShiftTemplateEntity {
    return ShiftTemplateEntity(
        id = id,
        profileId = profileId,
        name = name,
        shortLabel = shortLabel,
        colorKey = colorKey.name,
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        breakMinutes = breakMinutes,
        timeRoundingMinutes = timeRoundingMinutes,
        builtIn = builtIn,
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
