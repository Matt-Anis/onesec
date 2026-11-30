package com.mattanis.onesec.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mattanis.onesec.core.model.AppUsageSessionRecord
import com.mattanis.onesec.core.model.BlockEventRecord
import com.mattanis.onesec.core.model.LimitGroup
import com.mattanis.onesec.core.model.LimitPeriod
import com.mattanis.onesec.core.model.LimitScope
import com.mattanis.onesec.core.model.PhoneUnlockRecord

@Entity(tableName = "limit_groups")
data class LimitGroupEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "packages_csv")
    val packagesCsv: String,
    @ColumnInfo(name = "limit_minutes")
    val limitMinutes: Int,
    @ColumnInfo(name = "scope")
    val scope: String,
    @ColumnInfo(name = "period")
    val period: String,
    @ColumnInfo(name = "enabled")
    val enabled: Boolean,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long,
) {
    fun toDomain(): LimitGroup = LimitGroup(
        id = id,
        name = name,
        packageNames = packagesCsv
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet(),
        limitMinutes = LimitGroup.clampMinutes(limitMinutes),
        scope = LimitScope.fromRaw(scope),
        period = LimitPeriod.fromRaw(period),
        enabled = enabled,
        createdAtMs = createdAtMs,
    )

    companion object {
        fun fromDomain(group: LimitGroup): LimitGroupEntity = LimitGroupEntity(
            id = group.id,
            name = group.name.trim(),
            packagesCsv = group.packageNames.map { it.trim() }.filter { it.isNotEmpty() }.sorted().joinToString(","),
            limitMinutes = LimitGroup.clampMinutes(group.limitMinutes),
            scope = group.scope.name,
            period = group.period.name,
            enabled = group.enabled,
            createdAtMs = group.createdAtMs,
        )
    }
}

@Entity(
    tableName = "app_usage_sessions",
    indices = [
        Index(value = ["package_name", "end_ms"]),
        Index(value = ["end_ms"]),
    ],
)
data class AppUsageSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "start_ms")
    val startMs: Long,
    @ColumnInfo(name = "end_ms")
    val endMs: Long,
) {
    fun toRecord(): AppUsageSessionRecord = AppUsageSessionRecord(
        id = id,
        packageName = packageName,
        startMs = startMs,
        endMs = endMs,
    )
}

@Entity(
    tableName = "block_events",
    indices = [
        Index(value = ["timestamp_ms"]),
        Index(value = ["group_id", "timestamp_ms"]),
    ],
)
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "group_id")
    val groupId: Long,
    @ColumnInfo(name = "group_name")
    val groupName: String,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "timestamp_ms")
    val timestampMs: Long,
) {
    fun toRecord(): BlockEventRecord = BlockEventRecord(
        id = id,
        groupId = groupId,
        groupName = groupName,
        packageName = packageName,
        timestampMs = timestampMs,
    )
}

@Entity(
    tableName = "phone_unlocks",
    indices = [
        Index(value = ["timestamp_ms"]),
    ],
)
data class PhoneUnlockEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "timestamp_ms")
    val timestampMs: Long,
) {
    fun toRecord(): PhoneUnlockRecord = PhoneUnlockRecord(
        id = id,
        timestampMs = timestampMs,
    )
}
