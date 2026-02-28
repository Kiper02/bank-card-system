package com.example.bankcards.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Метаданные пагинации")
public class PaginationMetaDTO {

    @Schema(description = "Текущая страница", example = "1")
    private Integer page;

    @Schema(description = "Количество элементов на странице", example = "20")
    private Integer limit;

    @Schema(description = "Общее количество элементов", example = "150")
    private Integer total;

    @Schema(description = "Общее количество страниц", example = "8")
    private Integer totalPages;

    @Schema(description = "Есть ли следующая страница", example = "true")
    private Boolean hasNext;

    @Schema(description = "Есть ли предыдущая страница", example = "false")
    private Boolean hasPrev;

    public static PaginationMetaDTO of(Integer page, Integer limit, Long total) {
        PaginationMetaDTO meta = new PaginationMetaDTO();
        meta.setPage(page);
        meta.setLimit(limit);
        meta.setTotal(total != null ? total.intValue() : 0);

        int totalPages = (int) Math.ceil((double) meta.getTotal() / limit);
        meta.setTotalPages(totalPages);
        meta.setHasNext(page < totalPages);
        meta.setHasPrev(page > 1);

        return meta;
    }
}