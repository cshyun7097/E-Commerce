package study.seunghyun.ecommerce.domain.order.dto;

import jakarta.validation.constraints.NotNull;
import study.seunghyun.ecommerce.domain.order.domain.OrderStatus;

public record OrderStatusRequest(@NotNull OrderStatus status) {
}
