package study.seunghyun.ecommerce.domain.delivery.service;

import study.seunghyun.ecommerce.domain.delivery.dto.DeliveryResponse;
import study.seunghyun.ecommerce.domain.delivery.dto.DeliveryStatusRequest;

// 생성·삭제는 주문 생성·취소 시 자동 (Order), 여기서는 판매자의 상태 변경만
public interface DeliveryService {

    DeliveryResponse getStoreDelivery(String loginId, Long storeId, Long orderId);

    DeliveryResponse changeStatus(String loginId, Long storeId, Long orderId, DeliveryStatusRequest request);
}
