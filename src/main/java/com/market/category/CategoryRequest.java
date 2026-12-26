package com.market.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Введите название")
        @Size(max = 100, message = "Название не должно быть длиннее 100 символов")
        String name) {

    public CategoryRequest {
        name = name == null ? null : name.strip();
    }
}
