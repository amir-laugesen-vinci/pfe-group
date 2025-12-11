package be.vinci.pfe.model.mapper

import be.vinci.pfe.db.entity.LeaveEntity
import be.vinci.pfe.db.entity.SyncStatus
import be.vinci.pfe.model.dto.LeaveDto

// DTO -> Entity
fun LeaveDto.toEntity() = LeaveEntity(
    localId = 0,
    remoteId = id,
    syncStatus = SyncStatus.SYNCED,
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
    canApprove = canApprove,
    canRefuse = canRefuse,
    canValidate = canValidate,
    remainingAlloc = remainingAlloc,
)

// Entity -> DTO
fun LeaveEntity.toDto() = LeaveDto(
    id = remoteId ?: 0,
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
    canApprove = canApprove,
    syncStatus = syncStatus
)
