package com.example.bankcards.dto;

import com.example.bankcards.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Schema(description = "Ответ с данными пользователя")
public class UserResponseDTO {

    @Schema(description = "ID пользователя", example = "123e4567-e89b-12d3-a456-426614174000")
    private UUID id;

    @Schema(description = "Имя пользователя", example = "john_doe")
    private String username;

    @Schema(description = "Email пользователя", example = "john@example.com")
    private String email;

    @Schema(description = "Роль пользователя", example = "ROLE_USER", allowableValues = {"ROLE_USER", "ROLE_ADMIN"})
    private Role role;

    @Schema(description = "Дата создания пользователя", example = "2024-01-01T12:00:00")
    private LocalDateTime createdAt;
}