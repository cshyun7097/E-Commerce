package study.seunghyun.ecommerce.domain.order.domain;

public enum OrderStatus {
    ORDERED, SHIPPING, DELIVERED, CANCELED;

    // 판매자가 바꿀 수 있는 다음 상태. 배송완료·취소 이후는 없음
    public OrderStatus next() {
        return switch (this) {
            case ORDERED -> SHIPPING;
            case SHIPPING -> DELIVERED;
            default -> null;
        };
    }
}
