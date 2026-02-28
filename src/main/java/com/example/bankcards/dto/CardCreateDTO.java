package com.example.bankcards.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Schema(description = "DTO для создания карты")
public class CardCreateDTO {

    @Schema(description = "ID владельца (если не указан, используется текущий пользователь)",
            example = "123e4567-e89b-12d3-a456-426614174000",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private UUID userId;

    @Schema(description = "Имя владельца карты",
            example = "John Doe",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minLength = 2,
            maxLength = 100)
    @NotBlank(message = "Card holder name is required")
    private String cardHolder;

    @Schema(description = "Номер карты (16 цифр)",
            example = "1234567890123456",
            requiredMode = Schema.RequiredMode.REQUIRED,
            pattern = "^[0-9]{16}$")
    @NotBlank(message = "Card number is required")
    private String cardNumber;

    @Schema(description = "Срок действия карты в формате MM/YY",
            example = "12/25",
            requiredMode = Schema.RequiredMode.REQUIRED,
            pattern = "^(0[1-9]|1[0-2])/([0-9]{2})$")
    @Pattern(regexp = "^(0[1-9]|1[0-2])/([0-9]{2})$",
            message = "Expiry date must be in format MM/YY")
    private String expiryDate;

    @Schema(description = "Начальный баланс карты",
            example = "1000.00",
            defaultValue = "0.00",
            minimum = "0")
    private BigDecimal initialBalance;
}