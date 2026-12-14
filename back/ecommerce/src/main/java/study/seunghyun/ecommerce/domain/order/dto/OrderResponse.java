package study.seunghyun.ecommerce.domain.order.dto;

import lombok.Builder;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.domain.OrderStatus;

import java.time.Instant;
import java.util.List;

@Builder
public record OrderResponse(Long id, OrderStatus status, String address, String receiverName, String receiverPhone,
                            Long memberId, Long storeId, List<OrderItemResponse> items, long totalPrice,
                            Instant createdAt) {

    public static OrderResponse from(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .status(order.getStatus())
                .address(order.getAddress())
                .receiverName(order.getReceiverName())
                .receiverPhone(order.getReceiverPhone())
                .memberId(order.getMember().getId())
                .storeId(order.getStore().getId())
                .items(order.getItems().stream().map(OrderItemResponse::from).toList())
                .totalPrice(order.getTotalPrice())
                .createdAt(order.getCreatedAt())
                .build();
    }
}
