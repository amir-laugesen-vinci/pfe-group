package be.vinci.pfe.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import be.vinci.pfe.db.LeaveEntity

@Dao
interface LeaveDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(leave: List<LeaveEntity>)

    // pour un enployer de bas niveau
    @Query("SELECT * FROM leave")
    suspend fun getMyLeave(): List<LeaveEntity>
}