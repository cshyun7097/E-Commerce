package study.seunghyun.ecommerce.domain.delivery.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.delivery.domain.Delivery;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.delivery.dto.DeliveryResponse;
import study.seunghyun.ecommerce.domain.delivery.dto.DeliveryStatusRequest;
import study.seunghyun.ecommerce.domain.delivery.repository.DeliveryRepository;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

@Service
@RequiredArgsConstructor
@Transactional
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final StoreAccess storeAccess;

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse getStoreDelivery(String loginId, Long storeId, Long orderId) {
        return DeliveryResponse.from(getStoreOwnDelivery(loginId, storeId, orderId));
    }

    @Override
    public DeliveryResponse changeStatus(String loginId, Long storeId, Long orderId, DeliveryStatusRequest request) {
        Delivery delivery = getStoreOwnDelivery(loginId, storeId, orderId);
        if (request.status() == DeliveryStatus.SHIPPING) {
            delivery.getOrder().requirePaidForShipping();
            boolean managedPayment = delivery.getOrder().getPaymentStatus() != null;
            if (managedPayment || request.carrier() != null || request.trackingNumber() != null) {
                if (request.carrier() == null || request.carrier().isBlank()
                        || request.trackingNumber() == null || request.trackingNumber().isBlank()) {
                    throw new BusinessException(ErrorCode.INVALID_INPUT);
                }
                delivery.setTracking(request.carrier(), request.trackingNumber());
            }
        }
        delivery.changeStatus(request.status());
        try {
            deliveryRepository.flush();
        } catch (OptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.DELIVERY_VERSION_CONFLICT);
        }
        return DeliveryResponse.from(delivery);
    }

    // 본인 상점의 주문만. 취소된 주문은 배송 정보가 삭제되어 NOT_FOUND
    private Delivery getStoreOwnDelivery(String loginId, Long storeId, Long orderId) {
        storeAccess.requireActiveOwnedStore(loginId, storeId);
        return deliveryRepository.findByOrderId(orderId)
                .filter(d -> d.getOrder().getStore().getId().equals(storeId))
                .orElseThrow(() -> new BusinessException(ErrorCode.DELIVERY_NOT_FOUND));
    }
}
