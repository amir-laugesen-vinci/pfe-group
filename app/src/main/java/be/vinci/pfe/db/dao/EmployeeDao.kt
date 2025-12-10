package be.vinci.pfe.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import be.vinci.pfe.db.entity.EmployeeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EmployeeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(employee: EmployeeEntity)

    @Query("SELECT * FROM employee")
    suspend fun getAll(): List<EmployeeEntity>

    @Query("SELECT * FROM employee WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): EmployeeEntity?

//    @Query("SELECT * FROM employee WHERE id = :userId LIMIT 1")
//    suspend fun getByUserId(userId: Int): EmployeeEntity?

    @Query("SELECT * FROM employee WHERE id = :id LIMIT 1")
    fun observeById(id: Int): Flow<EmployeeEntity?>

    @Query("SELECT * FROM employee WHERE userId = :userId LIMIT 1")
    suspend fun getByUserId(userId: Int): EmployeeEntity?
}
