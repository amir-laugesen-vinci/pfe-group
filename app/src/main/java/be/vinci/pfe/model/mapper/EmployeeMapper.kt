package be.vinci.pfe.model.mapper

import be.vinci.pfe.db.entity.EmployeeEntity
import be.vinci.pfe.model.dto.EmployeeDto

// DTO -> Entity
fun EmployeeDto.toEntity() = EmployeeEntity(
    id = id,
    name = name,
    workEmail = workEmail,
    workPhone = workPhone,
    mobilePhone = mobilePhone,
    imageBase64 = imageBase64,
    userId = userId,
    manager = manager,
    department = department,
    jobId = jobId,
    jobTitle = jobTitle,
    isManager = isManager,
    leaveManagerId = leaveManagerId,
    role = role
)

// Entity -> DTO
fun EmployeeEntity.toDto() = EmployeeDto(
    id = id,
    name = name,
    workEmail = workEmail,
    workPhone = workPhone,
    mobilePhone = mobilePhone,
    manager = manager,
    department = department,
    imageBase64 = imageBase64,
    userId = userId,
    jobId = jobId,
    jobTitle = jobTitle,
    isManager = isManager,
    leaveManagerId = leaveManagerId,
    role = role
)