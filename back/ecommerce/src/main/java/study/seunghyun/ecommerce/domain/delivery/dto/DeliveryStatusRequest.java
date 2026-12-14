package study.seunghyun.ecommerce.domain.delivery.dto;

import jakarta.validation.constraints.NotNull;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;

public record DeliveryStatusRequest(@NotNull DeliveryStatus status) {
}
