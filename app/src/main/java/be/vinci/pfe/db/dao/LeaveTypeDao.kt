package be.vinci.pfe.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import be.vinci.pfe.db.entity.LeaveTypeEntity

@Dao
interface LeaveTypeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(type: LeaveTypeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(types: List<LeaveTypeEntity>)

    @Query("SELECT * FROM leave_type")
    suspend fun getAllTypes(): List<LeaveTypeEntity>

    @Query("SELECT * FROM leave_type WHERE id = :id")
    suspend fun getTypeById(id: Int): LeaveTypeEntity?
}