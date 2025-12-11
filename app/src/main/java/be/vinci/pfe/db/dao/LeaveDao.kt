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

    @Query("SELECT * FROM leaves WHERE employeeId = :employeeId ORDER BY remoteId DESC")
    fun getLeavesByEmployeeFlow(employeeId: Int): Flow<List<LeaveEntity>>

    @Query("SELECT * FROM leaves WHERE employeeId = :employeeId ORDER BY remoteId DESC")
    fun getLeavesByEmployee(employeeId: Int): List<LeaveEntity>

    @Query("DELETE FROM leaves WHERE syncStatus = :status")
    suspend fun deleteByStatus(status: SyncStatus)

    @Query("DELETE FROM leaves WHERE remoteId = :id")
    suspend fun deleteByRemoteId(id: Int)

    @Query("SELECT * FROM leaves WHERE syncStatus = :status ORDER BY remoteId DESC")
    suspend fun getLeavesBySyncStatus(status: SyncStatus): List<LeaveEntity>

    // Pour mettre à jour après une synchro réussie
    @Query("UPDATE leaves SET remoteId = :odooId, syncStatus = 'SYNCED' WHERE localId = :localId")
    suspend fun confirmSync(localId: Long, odooId: Int)

    @Query("UPDATE leaves SET syncStatus = 'TO_APPROVE' WHERE remoteId = :id")
    suspend fun approveLeaveOffline(id: Int)

    @Query("UPDATE leaves SET syncStatus = 'TO_REFUSE' WHERE remoteId = :id")
    suspend fun refuseLeaveOffline(id: Int)

    @Query("SELECT * FROM leaves ORDER BY remoteId DESC")
    suspend fun getAllLeaves(): List<LeaveEntity>

    @Query("SELECT * FROM leaves WHERE remoteId = :id")
    suspend fun getLeaveById(id: Int): LeaveEntity

    @Query("UPDATE leaves SET state = :newState WHERE remoteId = :id")
    suspend fun updateState(newState: String, id: Int)

    @Query("SELECT * FROM leaves")
    fun getAllLeavesFlow(): Flow<List<LeaveEntity>>

    @Query("DELETE FROM leaves WHERE syncStatus = :status AND employeeId = :employeeId")
    suspend fun deleteByStatusForEmployee(status: SyncStatus, employeeId: Int)
}