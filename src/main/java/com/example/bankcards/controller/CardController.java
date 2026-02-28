package com.example.bankcards.controller;

import com.example.bankcards.dto.*;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/cards")
@RequiredArgsConstructor
@Tag(name = "Карты", description = "Управление банковскими картами")
@SecurityRequirement(name = "Bearer Authentication")
public class CardController {

    private final CardService cardService;

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_USER')")
    @Operation(
            summary = "Создание новой карты",
            description = "Позволяет пользователю создать новую карту"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Карта успешно создана",
                    content = @Content(schema = @Schema(implementation = CardResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Неверные данные запроса"),
            @ApiResponse(responseCode = "401", description = "Не авторизован"),
            @ApiResponse(responseCode = "409", description = "Карта с таким номером уже существует")
    })
    public ResponseEntity<CardResponseDTO> createCard(
            @Valid @RequestBody CardCreateDTO dto,
            @Parameter(description = "Текущий авторизованный пользователь", hidden = true)
            @AuthenticationPrincipal User user
    ) {
        CardResponseDTO created = cardService.create(dto, user.getId());
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping
    @PreAuthorize("hasAuthority('ROLE_USER')")
    @Operation(
            summary = "Обновление карты",
            description = "Позволяет обновить данные карты (владелец или администратор)"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Карта успешно обновлена"),
            @ApiResponse(responseCode = "400", description = "Неверные данные запроса"),
            @ApiResponse(responseCode = "403", description = "Нет прав для обновления"),
            @ApiResponse(responseCode = "404", description = "Карта не найдена")
    })
    public ResponseEntity<CardResponseDTO> updateCard(
            @Valid @RequestBody CardUpdateDTO dto,
            @AuthenticationPrincipal User user
    ) {
        CardResponseDTO updated = cardService.update(dto, user);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(
            summary = "Удаление карты",
            description = "Полное удаление карты из системы (только для администратора)"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Карта успешно удалена"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав"),
            @ApiResponse(responseCode = "404", description = "Карта не найдена")
    })
    public ResponseEntity<Void> deleteCard(
            @Parameter(description = "ID карты для удаления", example = "123e4567-e89b-12d3-a456-426614174000")
            @PathVariable UUID id,
            @AuthenticationPrincipal User admin
    ) {
        cardService.deleteCard(id, admin);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/my")
    @PreAuthorize("hasAuthority('ROLE_USER')")
    @Operation(
            summary = "Получение своих карт",
            description = "Возвращает список карт текущего пользователя с фильтрацией и пагинацией"
    )
    public ResponseEntity<PaginatedResponseDTO<CardResponseDTO>> findMyCards(
            @Parameter(description = "Параметры фильтрации и пагинации")
            @ModelAttribute CardsQueryDTO query,
            @AuthenticationPrincipal User user
    ) {
        query.setOwnerId(user.getId());
        PaginatedResponseDTO<CardResponseDTO> cards = cardService.findAll(query);
        return ResponseEntity.ok(cards);
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasAuthority('ROLE_USER')")
    @Operation(
            summary = "Перевод между своими картами",
            description = "Позволяет перевести средства между картами текущего пользователя"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Перевод выполнен успешно"),
            @ApiResponse(responseCode = "400", description = "Недостаточно средств или неверные данные"),
            @ApiResponse(responseCode = "403", description = "Попытка перевода на чужую карту"),
            @ApiResponse(responseCode = "404", description = "Карта не найдена")
    })
    public ResponseEntity<Map<String, Object>> transfer(
            @Valid @RequestBody TransferRequestDTO transferDTO,
            @AuthenticationPrincipal User user
    ) {
        boolean success = cardService.transfer(transferDTO, user);

        Map<String, Object> response = new HashMap<>();
        response.put("success", success);
        response.put("message", "Transfer completed successfully");
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(response);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @Operation(
            summary = "Получение всех карт",
            description = "Возвращает список всех карт с фильтрацией и пагинацией (только для администратора)"
    )
    public ResponseEntity<PaginatedResponseDTO<CardResponseDTO>> findAll(
            @ModelAttribute CardsQueryDTO query
    ) {
        PaginatedResponseDTO<CardResponseDTO> cards = cardService.findAll(query);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_USER')")
    @Operation(
            summary = "Получение карты по ID",
            description = "Возвращает информацию о конкретной карте (доступно владельцу или администратору)"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Карта найдена"),
            @ApiResponse(responseCode = "403", description = "Нет прав для просмотра"),
            @ApiResponse(responseCode = "404", description = "Карта не найдена")
    })
    public ResponseEntity<CardResponseDTO> findById(
            @Parameter(description = "ID карты", example = "123e4567-e89b-12d3-a456-426614174000")
            @PathVariable UUID id,
            @AuthenticationPrincipal User user
    ) {
        CardResponseDTO card = cardService.findById(id, user);
        return ResponseEntity.ok(card);
    }
}