package study.seunghyun.ecommerce.domain.order.dto;

import lombok.Builder;
import study.seunghyun.ecommerce.domain.order.domain.PaymentStatus;
import study.seunghyun.ecommerce.domain.delivery.dto.DeliveryResponse;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.domain.OrderStatus;

import java.time.Instant;
import java.util.List;

@Builder
public record OrderResponse(Long id, OrderStatus status, DeliveryStatus deliveryStatus, String address, String receiverName, String receiverPhone,
                            Long memberId, Long storeId, List<OrderItemResponse> items, long totalPrice,
                            Instant createdAt, DeliveryResponse delivery, PaymentStatus paymentStatus,
                            Instant paidAt, Instant refundedAt, String paymentInstructions) {

    public static OrderResponse from(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .status(order.getStatus())
                // 취소된 주문은 배송 현황이 없음
                .deliveryStatus(order.getDelivery() == null ? null : order.getDelivery().getStatus())
                .address(order.getAddress())
                .receiverName(order.getReceiverName())
                .receiverPhone(order.getReceiverPhone())
                .memberId(order.getMember().getId())
                .storeId(order.getStore().getId())
                .items(order.getItems().stream().map(OrderItemResponse::from).toList())
                .totalPrice(order.getTotalPrice())
                .createdAt(order.getCreatedAt())
                .delivery(order.getDelivery() == null ? null : DeliveryResponse.from(order.getDelivery()))
                .paymentStatus(order.getPaymentStatus())
                .paidAt(order.getPaidAt())
                .paymentInstructions(order.getPaymentInstructions())
                .refundedAt(order.getRefundedAt())
                .build();
    }
}
