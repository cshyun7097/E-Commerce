package study.seunghyun.ecommerce.domain.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductDetailUpdateRequest(@NotBlank @Size(max = 20) String size,
                                         @NotNull @PositiveOrZero @Max(1_000_000) Integer stock,
                                         @NotNull @PositiveOrZero @Max(100_000_000) Long price,
                                         @NotNull @PositiveOrZero Long version) {
}
