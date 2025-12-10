package be.vinci.pfe.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import be.vinci.pfe.db.entity.LeaveAllocationEntity

@Dao
interface LeaveAllocationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(allocations: List<LeaveAllocationEntity>)

    @Query("SELECT * FROM allocations WHERE employeeId = :employeeId")
    suspend fun getAllocationsByEmployee(employeeId: Int): List<LeaveAllocationEntity>

    // Vide la table pour cet employé avant de remettre à jour (évite les vieux soldes)
    @Query("DELETE FROM allocations WHERE employeeId = :employeeId")
    suspend fun clearAllocationsForEmployee(employeeId: Int)
}