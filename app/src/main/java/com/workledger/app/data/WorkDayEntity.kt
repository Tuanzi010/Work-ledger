package com.workledger.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import com.workledger.app.domain.DayStatus
import com.workledger.app.domain.LeavePortion
import com.workledger.app.domain.LeaveType
import com.workledger.app.domain.ShiftColorKey
import com.workledger.app.domain.ShiftType
import com.workledger.app.domain.WorkDay
import java.time.LocalDate

@Entity(
    tableName = "work_days",
    indices = [Index(value = ["profileId", "date"], unique = true)],
)
data class WorkDayEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val profileId: String = "default",
    val date: String,
    val status: String,
    val shift: String,
    val totalMinutes: Int,
    val regularMinutes: Int?,
    val overtimeMinutes: Int?,
    val startMinuteOfDay: Int?,
    val endMinuteOfDay: Int?,
    val breakMinutes: Int?,
    val timeRoundingMinutes: Int?,
    val shiftTemplateId: String?,
    val shiftTemplateName: String?,
    val shiftShortLabel: String?,
    val shiftColorKey: String?,
    val leaveType: String? = null,
    @ColumnInfo(defaultValue = "'FULL'")
    val leavePortion: String = LeavePortion.FULL.name,
    @ColumnInfo(defaultValue = "0")
    val leavePaid: Boolean = false,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
)

fun WorkDayEntity.toDomain(): WorkDay {
    return WorkDay(
        id = id,
        profileId = profileId,
        date = LocalDate.parse(date),
        status = DayStatus.values().firstOrNull { it.name == status } ?: DayStatus.WORKING,
        shift = ShiftType.values().firstOrNull { it.name == shift } ?: ShiftType.DAY,
        totalMinutes = totalMinutes,
        regularMinutes = regularMinutes,
        overtimeMinutes = overtimeMinutes,
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        breakMinutes = breakMinutes,
        timeRoundingMinutes = timeRoundingMinutes,
        shiftTemplateId = shiftTemplateId,
        shiftTemplateName = shiftTemplateName,
        shiftShortLabel = shiftShortLabel,
        shiftColorKey = shiftColorKey?.let { stored ->
            ShiftColorKey.values().firstOrNull { it.name == stored }
        },
        leaveType = leaveType?.let { stored ->
            LeaveType.values().firstOrNull { it.name == stored }
        },
        leavePortion = LeavePortion.values()
            .firstOrNull { it.name == leavePortion }
            ?: LeavePortion.FULL,
        leavePaid = leavePaid,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun WorkDay.toEntity(): WorkDayEntity {
    return WorkDayEntity(
        id = id,
        profileId = profileId,
        date = date.toString(),
        status = status.name,
        shift = shift.name,
        totalMinutes = totalMinutes,
        regularMinutes = regularMinutes,
        overtimeMinutes = overtimeMinutes,
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        breakMinutes = breakMinutes,
        timeRoundingMinutes = timeRoundingMinutes,
        shiftTemplateId = shiftTemplateId,
        shiftTemplateName = shiftTemplateName,
        shiftShortLabel = shiftShortLabel,
        shiftColorKey = shiftColorKey?.name,
        leaveType = leaveType?.name,
        leavePortion = leavePortion.name,
        leavePaid = leavePaid,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
