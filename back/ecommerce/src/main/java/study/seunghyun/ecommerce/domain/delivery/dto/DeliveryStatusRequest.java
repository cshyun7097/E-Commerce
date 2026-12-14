package study.seunghyun.ecommerce.domain.delivery.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;

public record DeliveryStatusRequest(@NotNull DeliveryStatus status, @Size(max = 50) String carrier,
                                    @Size(max = 50) String trackingNumber) {
    public DeliveryStatusRequest(DeliveryStatus status) {
        this(status, null, null);
    }
}
