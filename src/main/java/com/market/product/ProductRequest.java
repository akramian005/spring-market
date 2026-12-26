package com.market.product;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Введите название")
        @Size(max = 200, message = "Название не должно быть длиннее 200 символов")
        String name,

        @NotNull(message = "Введите цену")
        @Positive(message = "Цена должна быть больше нуля")
        @Digits(integer = 10, fraction = 2, message = "В цене может быть до 10 цифр и до 2 знаков после запятой")
        BigDecimal price,

        @NotNull(message = "Выберите категорию")
        Long categoryId) {

    public ProductRequest {
        name = name == null ? null : name.strip();
    }
}
