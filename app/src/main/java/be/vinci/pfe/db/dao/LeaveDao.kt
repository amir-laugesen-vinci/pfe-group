package be.vinci.pfe.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import be.vinci.pfe.db.entity.LeaveEntity

@Dao
interface LeaveDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(employee: LeaveEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(list: List<LeaveEntity>)

    @Query("SELECT * FROM leaves WHERE employeeId = :employeeId")
    suspend fun getLeavesByEmployee(employeeId: Int): List<LeaveEntity>
}