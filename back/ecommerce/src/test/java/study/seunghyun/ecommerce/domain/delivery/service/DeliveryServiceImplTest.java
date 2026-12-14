package study.seunghyun.ecommerce.domain.delivery.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.delivery.dto.DeliveryStatusRequest;
import study.seunghyun.ecommerce.domain.delivery.repository.DeliveryRepository;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class DeliveryServiceImplTest {

    DeliveryRepository deliveryRepository = mock(DeliveryRepository.class);
    StoreRepository storeRepository = mock(StoreRepository.class);
    DeliveryServiceImpl service = new DeliveryServiceImpl(deliveryRepository, new StoreAccess(storeRepository));

    Member buyer = Member.builder().name("구매자").phoneNumber("01012345678").address("서울")
            .loginId("buyer1").password("x").role(Role.BUYER).build();
    Member seller = Member.builder().name("판매자").phoneNumber("01012345678").address("서울")
            .loginId("seller1").password("x").role(Role.SELLER).build();
    Store store = Store.builder().name("옷가게").member(seller).build();
    Order order = Order.builder().address("서울").receiverName("홍길동").receiverPhone("01012345678")
            .member(buyer).store(store).build();

    {
        ReflectionTestUtils.setField(store, "id", 1L);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(deliveryRepository.findByOrderId(1L)).thenReturn(Optional.of(order.getDelivery()));
    }

    DeliveryStatusRequest to(DeliveryStatus status) {
        return new DeliveryStatusRequest(status);
    }

    @Test
    void 주문하면_배송전으로_생성된다() {
        assertThat(order.getDelivery().getStatus()).isEqualTo(DeliveryStatus.READY);
    }

    @Test
    void 판매자는_배송전_배송중_배송완료_순서로만_바꾼다() {
        assertThatThrownBy(() -> service.changeStatus("seller1", 1L, 1L, to(DeliveryStatus.DELIVERED)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_DELIVERY_STATUS);

        assertThat(service.changeStatus("seller1", 1L, 1L, to(DeliveryStatus.SHIPPING)).status())
                .isEqualTo(DeliveryStatus.SHIPPING);
        assertThat(service.changeStatus("seller1", 1L, 1L, to(DeliveryStatus.DELIVERED)).status())
                .isEqualTo(DeliveryStatus.DELIVERED);

        assertThatThrownBy(() -> service.changeStatus("seller1", 1L, 1L, to(DeliveryStatus.READY)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_DELIVERY_STATUS);
    }

    @Test
    void 본인_상점의_주문만_바꿀_수_있다() {
        Store other = Store.builder().name("다른가게").member(seller).build();
        ReflectionTestUtils.setField(other, "id", 2L);
        when(storeRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.changeStatus("seller2", 1L, 1L, to(DeliveryStatus.SHIPPING)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_STORE_OWNER);
        assertThatThrownBy(() -> service.changeStatus("seller1", 2L, 1L, to(DeliveryStatus.SHIPPING)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DELIVERY_NOT_FOUND);
    }

    @Test
    void 구매자의_취소와_동시에_바꾸면_충돌로_처리한다() {
        doThrow(new OptimisticLockingFailureException("stale")).when(deliveryRepository).flush();

        assertThatThrownBy(() -> service.changeStatus("seller1", 1L, 1L, to(DeliveryStatus.SHIPPING)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DELIVERY_VERSION_CONFLICT);
    }
}
