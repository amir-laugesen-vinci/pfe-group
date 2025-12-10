package be.vinci.pfe.model.mapper

import be.vinci.pfe.db.entity.UserEntity
import be.vinci.pfe.model.dto.UserDto

fun UserDto.toEntity() = UserEntity(
    id = id,
    name = name,
    login = login,
    partnerId = partnerId,
    employeeId = employeeId
)

fun UserEntity.toDto() = UserDto(
    id = id,
    name = name,
    login = login,
    partnerId = partnerId,
    employeeId = employeeId,
    allGroupIds = null
)

