package study.seunghyun.ecommerce.domain.order.dto;

import study.seunghyun.ecommerce.domain.order.domain.OrderItem;

public record OrderItemResponse(Long productId, String productName, long price, int quantity, long totalPrice) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getProduct().getId(), item.getProductName(), item.getPrice(),
                item.getQuantity(), item.getTotalPrice());
    }
}
