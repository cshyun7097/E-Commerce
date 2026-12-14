package study.seunghyun.ecommerce.domain.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(@NotNull Long orderId,
                            @NotBlank @Size(max = 1000) String content) {
}
