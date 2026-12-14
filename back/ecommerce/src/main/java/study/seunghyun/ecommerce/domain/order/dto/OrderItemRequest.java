package study.seunghyun.ecommerce.domain.order.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// detailId: 사이즈(상품 상세정보) id
public record OrderItemRequest(@NotNull Long detailId,
                               @NotNull @Positive @Max(1000) Integer quantity) {
}
