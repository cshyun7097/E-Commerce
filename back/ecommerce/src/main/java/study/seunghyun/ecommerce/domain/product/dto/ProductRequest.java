package study.seunghyun.ecommerce.domain.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record ProductRequest(@NotBlank @Size(max = 100) String name,
                             @NotBlank @Size(max = 50) String code,
                             @Size(max = 2000) String description) {
}
