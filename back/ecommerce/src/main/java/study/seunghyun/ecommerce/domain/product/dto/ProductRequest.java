package study.seunghyun.ecommerce.domain.product.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;

// 재고는 사이즈별 상세정보(ProductDetail)에서 등록
@Builder
public record ProductRequest(@NotBlank @Size(max = 100) String name,
                             @NotBlank @Size(max = 50) String code,
                             @Size(max = 2000) String description,
                             @NotNull @PositiveOrZero @Max(1_000_000_000) Long price, @Size(max = 50) String category) {
    public ProductRequest(String name, String code, String description, Long price) {
        this(name, code, description, price, null);
    }
}
