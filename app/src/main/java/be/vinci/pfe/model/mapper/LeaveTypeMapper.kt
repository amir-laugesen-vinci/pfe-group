package be.vinci.pfe.model.mapper

import be.vinci.pfe.db.entity.LeaveTypeEntity
import be.vinci.pfe.model.dto.LeaveTypeDto

// DTO -> Entity
fun LeaveTypeDto.toEntity() = LeaveTypeEntity(
    id = id,
    name = name,
    timeType = timeType,
    color = color,
    durationType = durationType,
    validationType = validationType
)

// Entity -> DTO
fun LeaveTypeEntity.toDto() = LeaveTypeDto(
    id = id,
    name = name,
    timeType = timeType,
    color = color,
    durationType = durationType,
    validationType = validationType
)
