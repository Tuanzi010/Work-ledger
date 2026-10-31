package com.workledger.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.workledger.app.domain.DEFAULT_PROFILE_ID
import com.workledger.app.domain.IncomeAdjustment
import com.workledger.app.domain.IncomeAdjustmentType
import java.time.LocalDate

@Entity(
    tableName = "income_adjustments",
    indices = [Index(value = ["profileId", "cycleStart"])],
)
data class IncomeAdjustmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val profileId: String = DEFAULT_PROFILE_ID,
    val cycleStart: String,
    val cycleEnd: String,
    val type: String,
    val amountCents: Long,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
)

fun IncomeAdjustmentEntity.toDomain(): IncomeAdjustment {
    val parsedStart = LocalDate.parse(cycleStart)
    val parsedEnd = runCatching { LocalDate.parse(cycleEnd) }
        .getOrDefault(parsedStart)
    return IncomeAdjustment(
        id = id,
        profileId = profileId,
        cycleStart = parsedStart,
        cycleEnd = parsedEnd,
        type = IncomeAdjustmentType.values().firstOrNull { it.name == type }
            ?: IncomeAdjustmentType.BONUS,
        amountCents = amountCents,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun IncomeAdjustment.toEntity(): IncomeAdjustmentEntity {
    return IncomeAdjustmentEntity(
        id = id,
        profileId = profileId,
        cycleStart = cycleStart.toString(),
        cycleEnd = cycleEnd.toString(),
        type = type.name,
        amountCents = amountCents,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
