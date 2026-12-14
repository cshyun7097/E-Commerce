package study.seunghyun.ecommerce.domain.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 배송완료된 주문(orderId)에 포함된 상품(productId)에 대해 작성
public record ReviewRequest(@NotNull Long orderId,
                            @NotNull Long productId,
                            @NotBlank @Size(max = 1000) String content) {
}
