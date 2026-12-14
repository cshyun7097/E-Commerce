package study.seunghyun.ecommerce.domain.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import study.seunghyun.ecommerce.domain.product.domain.GarmentMeasurements;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ProductDetailUpdateRequest(@NotBlank @Size(max = 20) String size,
                                         @NotNull @PositiveOrZero @Max(1_000_000) Integer stock,
                                         @NotNull @PositiveOrZero @Max(100_000_000) Long price,
                                         @NotNull @PositiveOrZero Long version,
                                   @Size(max = 40) String color,
                                   @Valid GarmentMeasurements measurements) {
    public ProductDetailUpdateRequest(String size, Integer stock, Long price, Long version) {
        this(size, stock, price, version, null, null);
    }
}
