package com.example.bankcards.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Schema(description = "DTO для запроса перевода между картами")
public class TransferRequestDTO {

    @Schema(description = "ID карты-источника (с которой списываются средства)",
            example = "123e4567-e89b-12d3-a456-426614174000",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Source card ID is required")
    private UUID fromCardId;

    @Schema(description = "ID карты-назначения (на которую зачисляются средства)",
            example = "987fcdeb-51a2-43d7-9b56-124578963012",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Destination card ID is required")
    private UUID toCardId;

    @Schema(description = "Сумма перевода",
            example = "500.00",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minimum = "0.01")
    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private BigDecimal amount;
}