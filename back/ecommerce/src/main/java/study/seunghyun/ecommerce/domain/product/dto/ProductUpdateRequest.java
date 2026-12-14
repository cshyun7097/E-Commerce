package study.seunghyun.ecommerce.domain.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductUpdateRequest(@NotBlank @Size(max = 100) String name,
                                   @NotBlank @Size(max = 50) String code,
                                   @Size(max = 2000) String description,
                                   @NotNull @PositiveOrZero @Max(1_000_000_000) Long price,
                                   @NotNull @PositiveOrZero Long version, @Size(max = 50) String category) {
    public ProductUpdateRequest(String name, String code, String description, Long price, Long version) {
        this(name, code, description, price, version, null);
    }
}
