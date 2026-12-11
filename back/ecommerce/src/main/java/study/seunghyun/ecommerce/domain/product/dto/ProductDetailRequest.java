package study.seunghyun.ecommerce.domain.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

// 상한은 오입력(자릿수 실수) 방지용
public record ProductDetailRequest(@NotBlank @Size(max = 20) String size,
                                   @NotNull @PositiveOrZero @Max(1_000_000) Integer stock,
                                   @NotNull @PositiveOrZero @Max(100_000_000) Long price) {
}
