package be.vinci.pfe.db


import androidx.room.Database
import androidx.room.RoomDatabase
import be.vinci.pfe.db.dao.EmployeeDao
import be.vinci.pfe.db.dao.LeaveTypeDao
import be.vinci.pfe.db.dao.SubordinateDao
import be.vinci.pfe.db.dao.UserDao
import be.vinci.pfe.db.entity.UserEntity
import be.vinci.pfe.db.entity.EmployeeEntity
import be.vinci.pfe.db.entity.LeaveTypeEntity
import be.vinci.pfe.db.entity.SubordinateEntity

@Database(
    entities = [
        EmployeeEntity::class,
        UserEntity::class,
        LeaveTypeEntity::class,
        SubordinateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun leaveTypeDao(): LeaveTypeDao

    abstract fun subordinateDao(): SubordinateDao
}
