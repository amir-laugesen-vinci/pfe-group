package be.vinci.pfe.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import be.vinci.pfe.db.entity.SubordinateEntity

@Dao
interface SubordinateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(type: SubordinateEntity)

    @Query("SELECT * FROM subordinates")
    suspend fun getSubordinates()
}