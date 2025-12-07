package be.vinci.pfe.model.mapper

import be.vinci.pfe.db.LeaveEntity
import be.vinci.pfe.model.dto.LeaveDto


fun LeaveDto.toEntity(): LeaveEntity {
    return LeaveEntity(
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
        department = department
    )
}

fun LeaveEntity.toDto(): LeaveDto {
    return LeaveDto(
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
        department = department
    )
}