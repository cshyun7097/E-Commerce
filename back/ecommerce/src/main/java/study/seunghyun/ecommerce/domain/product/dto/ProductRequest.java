package study.seunghyun.ecommerce.domain.product.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;

@Builder
public record ProductRequest(@NotBlank @Size(max = 100) String name,
                             @NotBlank @Size(max = 50) String code,
                             @Size(max = 2000) String description,
                             @NotNull @PositiveOrZero @Max(1_000_000_000) Long price,
                             @NotNull @PositiveOrZero Integer stock) {
}
