package com.example.bankcards.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "Базовые параметры запроса")
public class BaseQueryDTO {

    @Schema(description = "Номер страницы", defaultValue = "1", example = "1")
    protected Integer page = 1;

    @Schema(description = "Количество элементов на странице", defaultValue = "20", example = "20")
    protected Integer limit = 20;

    public BaseQueryDTO(Integer page, Integer limit) {
        this.page = page != null ? page : 1;
        this.limit = limit != null ? limit : 20;
    }
}