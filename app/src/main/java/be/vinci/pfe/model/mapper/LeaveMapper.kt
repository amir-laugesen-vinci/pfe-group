package be.vinci.pfe.model.mapper

import be.vinci.pfe.db.entity.LeaveEntity
import be.vinci.pfe.model.dto.LeaveDto

// DTO -> Entity
fun LeaveDto.toEntity() = LeaveEntity(
    id = id,
    employeeId = employeeId,
    employeeName = employeeName,
    typeId = typeId,
    typeName = typeName,
    state = state,
    dateFrom = dateFrom,
    dateTo = dateTo,
    numberOfDays = numberOfDays,
    name = name,
    department = department,
    totalAlloc = totalAlloc,
    remainingAlloc = remainingAlloc,
    canValidate = canValidate,
    canRefuse = canRefuse,
    canApprove = canApprove
)

// Entity -> DTO
fun LeaveEntity.toDto() = LeaveDto(
    id = id,
    employeeId = employeeId,
    employeeName = employeeName,
    typeId = typeId,
    typeName = typeName,
    state = state,
    dateFrom = dateFrom,
    dateTo = dateTo,
    numberOfDays = numberOfDays,
    name = name,
    department = department,
    totalAlloc = totalAlloc,
    remainingAlloc = remainingAlloc,
    canValidate = canValidate,
    canRefuse = canRefuse,
    canApprove = canApprove
)
