package be.vinci.pfe.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import be.vinci.pfe.db.entity.LeaveEntity
import be.vinci.pfe.db.entity.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface LeaveDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(employee: LeaveEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(list: List<LeaveEntity>)

    @Query("SELECT * FROM leaves WHERE employeeId = :employeeId")
    fun getLeavesByEmployee(employeeId: Int): Flow<List<LeaveEntity>>

    @Query("DELETE FROM leaves WHERE syncStatus = :status")
    suspend fun deleteByStatus(status: SyncStatus)

    @Query("SELECT * FROM leaves WHERE syncStatus = :status")
    suspend fun getLeavesBySyncStatus(status: SyncStatus): List<LeaveEntity>

    // Pour mettre à jour après une synchro réussie
    @Query("UPDATE leaves SET remoteId = :odooId, syncStatus = 'SYNCED' WHERE localId = :localId")
    suspend fun confirmSync(localId: Long, odooId: Int)
}