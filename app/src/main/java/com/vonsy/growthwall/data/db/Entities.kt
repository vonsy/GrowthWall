package com.vonsy.growthwall.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.vonsy.growthwall.data.model.Gender
import com.vonsy.growthwall.data.model.MemberRole

/**
 * Child or family member profile (one-time entry, editable anytime).
 */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val genderCode: String, // "MALE" or "FEMALE"
    val birthDate: String,  // ISO-8601 "YYYY-MM-DD"
    val memberRoleCode: String = MemberRole.CHILD.code,
    val birthHeightCm: Double? = null,
    val birthWeightKg: Double? = null,
    val fatherHeightCm: Double? = null,
    val motherHeightCm: Double? = null,
    val avatarColorIndex: Int = 0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val gender: Gender get() = Gender.fromCode(genderCode)
    val memberRole: MemberRole get() = MemberRole.fromCode(memberRoleCode)
}

/**
 * Longitudinal growth measurement record (continuously appended).
 */
@Entity(
    tableName = "measurements",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["profileId"]),
        Index(value = ["profileId", "measuredDate"])
    ]
)
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val profileId: Long,
    val measuredDate: String, // ISO-8601 "YYYY-MM-DD"
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val headCircumferenceCm: Double? = null,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
