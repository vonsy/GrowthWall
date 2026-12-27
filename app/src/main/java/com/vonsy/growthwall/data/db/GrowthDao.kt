package com.vonsy.growthwall.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GrowthDao {

    @Query("SELECT * FROM profiles ORDER BY createdAtMillis ASC")
    fun observeAllProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY createdAtMillis ASC")
    suspend fun getAllProfilesOnce(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun getProfileById(id: Long): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: ProfileEntity)

    @Delete
    suspend fun deleteProfile(profile: ProfileEntity)

    @Query("SELECT * FROM measurements WHERE profileId = :profileId ORDER BY measuredDate ASC, id ASC")
    fun observeMeasurementsForProfile(profileId: Long): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements WHERE profileId = :profileId ORDER BY measuredDate ASC, id ASC")
    suspend fun getMeasurementsForProfileOnce(profileId: Long): List<MeasurementEntity>

    @Query("SELECT * FROM measurements ORDER BY profileId ASC, measuredDate ASC")
    suspend fun getAllMeasurementsOnce(): List<MeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: MeasurementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurements(measurements: List<MeasurementEntity>)

    @Update
    suspend fun updateMeasurement(measurement: MeasurementEntity)

    @Delete
    suspend fun deleteMeasurement(measurement: MeasurementEntity)

    @Query("DELETE FROM measurements WHERE id = :id")
    suspend fun deleteMeasurementById(id: Long)

    @Query("DELETE FROM profiles")
    suspend fun deleteAllProfiles()
}
