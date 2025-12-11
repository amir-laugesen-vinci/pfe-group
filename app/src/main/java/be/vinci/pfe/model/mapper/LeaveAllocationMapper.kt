package be.vinci.pfe.model.mapper

import be.vinci.pfe.db.entity.LeaveAllocationEntity
import be.vinci.pfe.model.dto.LeaveAllocationDto

fun LeaveAllocationEntity.toDto(): LeaveAllocationDto {
    return LeaveAllocationDto(
        id = this.id,
        employeeId = this.employeeId,
        employeeName = this.employeeName,
        leaveTypeId = this.leaveTypeId,
        leaveTypeName = this.leaveTypeName,
        numberOfDays = this.numberOfDays,
        state = this.state
    )
}

fun LeaveAllocationDto.toEntity(): LeaveAllocationEntity {
    return LeaveAllocationEntity(
        id = this.id,
        employeeId = this.employeeId ?: 0, // Gestion safe si null
        employeeName = this.employeeName,
        leaveTypeId = this.leaveTypeId,
        leaveTypeName = this.leaveTypeName,
        numberOfDays = this.numberOfDays,
        state = this.state
    )
}