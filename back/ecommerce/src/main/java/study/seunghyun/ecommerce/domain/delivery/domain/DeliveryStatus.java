package study.seunghyun.ecommerce.domain.delivery.domain;

// READY: 배송전, SHIPPING: 배송중, DELIVERED: 배송완료
public enum DeliveryStatus {
    READY, SHIPPING, DELIVERED;

    // 판매자가 바꿀 수 있는 다음 상태. 배송완료 이후는 없음
    public DeliveryStatus next() {
        return switch (this) {
            case READY -> SHIPPING;
            case SHIPPING -> DELIVERED;
            case DELIVERED -> null;
        };
    }
}
