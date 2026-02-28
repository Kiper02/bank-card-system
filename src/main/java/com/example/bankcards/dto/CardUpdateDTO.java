package com.example.bankcards.dto;

import com.example.bankcards.entity.CardStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Schema(description = "DTO для обновления карты")
public class CardUpdateDTO {

    @Schema(description = "ID карты для обновления",
            example = "123e4567-e89b-12d3-a456-426614174000",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private UUID cardId;

    @Schema(description = "Новое имя владельца",
            example = "Jane Doe",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String cardHolder;

    @Schema(description = "Новый номер карты",
            example = "9876543210987654",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String cardNumber;

    @Schema(description = "Новый срок действия",
            example = "11/26",
            pattern = "^(0[1-9]|1[0-2])/([0-9]{2})$")
    private String expiryDate;

    @Schema(description = "Новый баланс (только для админа)",
            example = "10000.00")
    private BigDecimal balance;

    @Schema(description = "Запрос на блокировку карты",
            example = "true")
    private Boolean isRequestBlock;

    @Schema(description = "Новый статус карты (только для админа)",
            example = "BLOCKED",
            allowableValues = {"ACTIVE", "BLOCKED", "DELETED"})
    private CardStatus status;
}