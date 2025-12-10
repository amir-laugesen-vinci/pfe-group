package be.vinci.pfe.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import be.vinci.pfe.db.entity.SubordinateEntity
import be.vinci.pfe.model.dto.SubordinateDto

@Dao
interface SubordinateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(type: SubordinateEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(type: List<SubordinateEntity>)

    @Query("SELECT * FROM subordinates")
    suspend fun getSubordinates():List<SubordinateDto>
}