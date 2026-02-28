package com.example.bankcards.dto;

import com.example.bankcards.entity.CardStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Параметры запроса для фильтрации и пагинации карт")
public class CardsQueryDTO extends BaseQueryDTO {

    @Schema(description = "Фильтр по статусу карты",
            example = "ACTIVE",
            allowableValues = {"ACTIVE", "BLOCKED", "DELETED"})
    private CardStatus status;

    @Schema(description = "Фильтр по ID владельца",
            example = "123e4567-e89b-12d3-a456-426614174000")
    private UUID ownerId;

    @Schema(description = "Поиск по маскированному номеру карты",
            example = "****1234")
    private String cardNumberMask;

    @Schema(description = "Фильтр по дате создания (от)",
            example = "2026-01-01")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate createdFrom;

    @Schema(description = "Фильтр по дате создания (до)",
            example = "2026-12-31")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate createdTo;

    @Schema(description = "Минимальный баланс",
            example = "1000.00",
            minimum = "0")
    private Double minBalance;

    @Schema(description = "Максимальный баланс",
            example = "50000.00",
            minimum = "0")
    private Double maxBalance;

    @Schema(description = "Поле для сортировки",
            example = "createdAt",
            allowableValues = {"createdAt", "balance", "cardHolder", "status"})
    private String sortBy = "createdAt";

    @Schema(description = "Направление сортировки",
            example = "DESC",
            allowableValues = {"ASC", "DESC"})
    private String sortDirection = "DESC";
}