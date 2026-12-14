package study.seunghyun.ecommerce.domain.order.dto;

import study.seunghyun.ecommerce.domain.order.domain.OrderItem;

// detailId: 판매자가 사이즈를 삭제했으면 null
public record OrderItemResponse(Long productId, Long detailId, String productName, String size, long price,
                                int quantity, long totalPrice, Long id, String color) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getProduct().getId(),
                item.getDetail() == null ? null : item.getDetail().getId(),
                item.getProductName(), item.getSize(), item.getPrice(), item.getQuantity(), item.getTotalPrice(), item.getId(), item.getColor());
    }
}
