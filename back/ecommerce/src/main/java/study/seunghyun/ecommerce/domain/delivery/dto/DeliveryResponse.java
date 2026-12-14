package study.seunghyun.ecommerce.domain.delivery.dto;

import lombok.Builder;
import study.seunghyun.ecommerce.domain.delivery.domain.Delivery;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;

import java.time.Instant;

@Builder
public record DeliveryResponse(Long id, Long orderId, DeliveryStatus status, Instant updatedAt,
                               String carrier, String trackingNumber) {

    public static DeliveryResponse from(Delivery delivery) {
        return DeliveryResponse.builder()
                .id(delivery.getId())
                .orderId(delivery.getOrder().getId())
                .status(delivery.getStatus())
                .updatedAt(delivery.getUpdatedAt())
                .carrier(delivery.getCarrier())
                .trackingNumber(delivery.getTrackingNumber())
                .build();
    }
}
