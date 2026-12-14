package study.seunghyun.ecommerce.domain.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import study.seunghyun.ecommerce.domain.product.domain.GarmentMeasurements;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

// 상한은 오입력(자릿수 실수) 방지용
public record ProductDetailRequest(@NotBlank @Size(max = 20) String size,
                                   @NotNull @PositiveOrZero @Max(1_000_000) Integer stock,
                                   @NotNull @PositiveOrZero @Max(100_000_000) Long price,
                                   @Size(max = 40) String color,
                                   @Valid GarmentMeasurements measurements) {
    public ProductDetailRequest(String size, Integer stock, Long price) {
        this(size, stock, price, null, null);
    }
}
