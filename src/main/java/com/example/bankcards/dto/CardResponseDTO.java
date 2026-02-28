package com.example.bankcards.dto;

import com.example.bankcards.entity.CardStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Schema(description = "DTO с данными карты для ответа")
public class CardResponseDTO {

    @Schema(description = "Уникальный идентификатор карты",
            example = "123e4567-e89b-12d3-a456-426614174000",
            accessMode = Schema.AccessMode.READ_ONLY)
    private UUID id;

    @Schema(description = "Маскированный номер карты",
            example = "**** **** **** 1234",
            accessMode = Schema.AccessMode.READ_ONLY)
    private String cardNumber;

    @Schema(description = "Имя владельца карты",
            example = "John Doe")
    private String cardHolder;

    @Schema(description = "Дата окончания срока действия",
            example = "2025-12-31")
    private LocalDate expiryDate;

    @Schema(description = "Статус карты",
            example = "ACTIVE",
            allowableValues = {"ACTIVE", "BLOCKED", "DELETED"})
    private CardStatus status;

    @Schema(description = "Текущий баланс",
            example = "5000.75")
    private BigDecimal balance;

    @Schema(description = "Дата создания карты",
            example = "2026-02-27T10:30:00",
            accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime createdAt;

    @Schema(description = "ID владельца карты",
            example = "123e4567-e89b-12d3-a456-426614174000",
            accessMode = Schema.AccessMode.READ_ONLY)
    private UUID ownerId;

    @Schema(description = "Email владельца карты",
            example = "user@example.com",
            accessMode = Schema.AccessMode.READ_ONLY)
    private String ownerEmail;

    @Schema(description = "Флаг запроса на блокировку",
            example = "false")
    private Boolean isRequestBlock;
}