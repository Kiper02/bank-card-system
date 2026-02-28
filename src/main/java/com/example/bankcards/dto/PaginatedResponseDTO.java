package com.example.bankcards.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Ответ с пагинацией")
public class PaginatedResponseDTO<T> {
    @Schema(description = "Массив элементов")
    private List<T> data;

    @Schema(description = "Метаданные пагинации")
    private PaginationMetaDTO meta;

    public static <T> PaginatedResponseDTO<T> of(List<T> data, PaginationMetaDTO meta) {
        PaginatedResponseDTO<T> response = new PaginatedResponseDTO<>();
        response.setData(data);
        response.setMeta(meta);
        return response;
    }

    public static <T> PaginatedResponseDTO<T> of(List<T> data, Integer page, Integer limit, Long total) {
        return of(data, PaginationMetaDTO.of(page, limit, total));
    }
}
