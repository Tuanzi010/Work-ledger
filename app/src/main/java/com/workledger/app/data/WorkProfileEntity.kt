package com.workledger.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.WorkProfile

@Entity(tableName = "work_profiles")
data class WorkProfileEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val colorKey: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

fun WorkProfileEntity.toDomain(): WorkProfile = WorkProfile(
    id = id,
    name = name,
    colorKey = ShiftColorKey.values().firstOrNull { it.name == colorKey }
        ?: ShiftColorKey.BLUE,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun WorkProfile.toEntity(): WorkProfileEntity = WorkProfileEntity(
    id = id,
    name = name,
    colorKey = colorKey.name,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
