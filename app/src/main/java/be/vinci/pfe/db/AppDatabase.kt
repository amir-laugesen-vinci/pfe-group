package be.vinci.pfe.db


import androidx.room.Database
import androidx.room.RoomDatabase
import be.vinci.pfe.db.dao.EmployeeDao
import be.vinci.pfe.db.dao.LeaveAllocationDao
import be.vinci.pfe.db.dao.LeaveDao
import be.vinci.pfe.db.dao.LeaveTypeDao
import be.vinci.pfe.db.dao.SubordinateDao
import be.vinci.pfe.db.dao.UserDao
import be.vinci.pfe.db.entity.UserEntity
import be.vinci.pfe.db.entity.EmployeeEntity
import be.vinci.pfe.db.entity.LeaveEntity
import be.vinci.pfe.db.entity.LeaveTypeEntity
import be.vinci.pfe.db.entity.SubordinateEntity
import be.vinci.pfe.db.entity.LeaveAllocationEntity

@Database(
    entities = [
        EmployeeEntity::class,
        UserEntity::class,
        LeaveTypeEntity::class,
        SubordinateEntity::class,
        LeaveEntity::class,
        LeaveAllocationEntity::class,
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun leaveTypeDao(): LeaveTypeDao
    abstract fun subordinateDao(): SubordinateDao
    abstract fun leaveDao(): LeaveDao

    abstract fun leaveAllocationDao(): LeaveAllocationDao
}
