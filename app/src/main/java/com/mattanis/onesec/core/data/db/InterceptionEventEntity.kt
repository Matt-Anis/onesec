package com.mattanis.onesec.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mattanis.onesec.core.analytics.InterceptionEventRecord
import com.mattanis.onesec.core.analytics.InterceptionOutcome

@Entity(
    tableName = "interception_events",
    indices = [
        Index(value = ["package_name", "timestamp_ms"]),
        Index(value = ["timestamp_ms"]),
    ],
)
data class InterceptionEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "timestamp_ms")
    val timestampMs: Long,
    @ColumnInfo(name = "delay_seconds")
    val delaySeconds: Int,
    @ColumnInfo(name = "outcome")
    val outcome: String,
) {
    fun toRecord(): InterceptionEventRecord = InterceptionEventRecord(
        id = id,
        packageName = packageName,
        timestampMs = timestampMs,
        delaySeconds = delaySeconds,
        outcome = InterceptionOutcome.fromRaw(outcome),
    )
}
