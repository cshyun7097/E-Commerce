package study.seunghyun.ecommerce.domain.order.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.domain.OrderStatus;
import study.seunghyun.ecommerce.domain.order.dto.*;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrderServiceImplTest {

    OrderRepository orderRepository = mock(OrderRepository.class);
    MemberRepository memberRepository = mock(MemberRepository.class);
    ProductRepository productRepository = mock(ProductRepository.class);
    StoreRepository storeRepository = mock(StoreRepository.class);
    OrderServiceImpl service = new OrderServiceImpl(orderRepository, memberRepository, productRepository,
            new StoreAccess(storeRepository));

    Member buyer = Member.builder().name("구매자").phoneNumber("01012345678").address("서울 집")
            .loginId("buyer1").password("x").role(Role.BUYER).build();
    Member seller = Member.builder().name("판매자").phoneNumber("01012345678").address("서울")
            .loginId("seller1").password("x").role(Role.SELLER).build();
    Store store = Store.builder().name("옷가게").member(seller).build();
    Product shirt = Product.builder().name("셔츠").code("SH-001").price(10000L).stock(5).store(store).build();
    Product pants = Product.builder().name("바지").code("PT-001").price(20000L).stock(5).store(store).build();

    OrderUpdateRequest updateRequest = new OrderUpdateRequest("부산", "김철수", "010-9999-8888");

    {
        ReflectionTestUtils.setField(store, "id", 1L);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(memberRepository.findByLoginId("buyer1")).thenReturn(Optional.of(buyer));
        when(productRepository.findById(10L)).thenReturn(Optional.of(shirt));
        when(productRepository.findById(20L)).thenReturn(Optional.of(pants));
    }

    OrderRequest request(Integer shirtQuantity, String address) {
        return OrderRequest.builder()
                .items(List.of(new OrderItemRequest(10L, shirtQuantity), new OrderItemRequest(20L, 1)))
                .address(address).receiverName("홍길동").receiverPhone("010-1234-5678").build();
    }

    Order order() {
        Order order = Order.builder().address("서울").receiverName("홍길동").receiverPhone("01012345678")
                .member(buyer).store(store).build();
        order.addItem(shirt, 2);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        return order;
    }

    @Test
    void 주문하면_서버가_상품_가격으로_합계를_계산하고_재고를_차감한다() {
        OrderResponse response = service.create("buyer1", request(2, "부산"));

        assertThat(response.totalPrice()).isEqualTo(10000L * 2 + 20000L);
        assertThat(response.items()).extracting(OrderItemResponse::productName).containsExactly("셔츠", "바지");
        assertThat(response.status()).isEqualTo(OrderStatus.ORDERED);
        assertThat(response.receiverPhone()).isEqualTo("01012345678");
        assertThat(shirt.getStock()).isEqualTo(3);
        verify(orderRepository).save(any());
    }

    @Test
    void 주소를_비우면_회원_주소로_배송한다() {
        assertThat(service.create("buyer1", request(1, " ")).address()).isEqualTo("서울 집");
    }

    @Test
    void 재고보다_많이_주문할_수_없다() {
        assertThatThrownBy(() -> service.create("buyer1", request(6, null)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.OUT_OF_STOCK);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void 판매중지_상품이나_비활성_상점의_상품은_주문할_수_없다() {
        pants.stopSale();
        assertThatThrownBy(() -> service.create("buyer1", request(1, null)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);

        store.deactivate();
        assertThatThrownBy(() -> service.create("buyer1", OrderRequest.builder()
                .items(List.of(new OrderItemRequest(10L, 1))).receiverName("홍길동").receiverPhone("01012345678").build()))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void 한_주문에_여러_상점의_상품을_담을_수_없다() {
        Store other = Store.builder().name("다른가게").member(seller).build();
        ReflectionTestUtils.setField(other, "id", 2L);
        when(productRepository.findById(20L)).thenReturn(Optional.of(
                Product.builder().name("모자").code("HT-001").price(5000L).stock(5).store(other).build()));

        assertThatThrownBy(() -> service.create("buyer1", request(1, null)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_MULTIPLE_STORES);
        assertThat(shirt.getStock()).isEqualTo(5);
    }

    @Test
    void 같은_상품의_동시_주문으로_버전이_바뀌면_충돌로_처리한다() {
        doThrow(new OptimisticLockingFailureException("stale")).when(orderRepository).flush();

        assertThatThrownBy(() -> service.create("buyer1", request(1, null)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_VERSION_CONFLICT);
    }

    @Test
    void 배송_전에는_배송지를_수정할_수_있고_배송이_시작되면_수정할_수_없다() {
        Order order = order();

        service.update("buyer1", 1L, updateRequest);
        assertThat(order.getAddress()).isEqualTo("부산");

        order.changeStatus(OrderStatus.SHIPPING);
        assertThatThrownBy(() -> service.update("buyer1", 1L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS);
    }

    @Test
    void 취소하면_재고를_되돌리고_기록은_남긴다() {
        Order order = order();

        service.cancel("buyer1", 1L);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELED);
        assertThat(shirt.getStock()).isEqualTo(5);
        verify(orderRepository, never()).delete(any());
        assertThatThrownBy(() -> service.cancel("buyer1", 1L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS);
    }

    @Test
    void 남의_주문은_조회_수정_취소할_수_없다() {
        order();

        assertThatThrownBy(() -> service.getMyOrder("buyer2", 1L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
        assertThatThrownBy(() -> service.update("buyer2", 1L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
        assertThatThrownBy(() -> service.cancel("buyer2", 1L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
    }

    @Test
    void 판매자는_주문됨_배송중_배송완료_순서로만_상태를_바꾼다() {
        Order order = order();

        assertThatThrownBy(() -> service.changeStatus("seller1", 1L, 1L, new OrderStatusRequest(OrderStatus.DELIVERED)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS);
        service.changeStatus("seller1", 1L, 1L, new OrderStatusRequest(OrderStatus.SHIPPING));
        service.changeStatus("seller1", 1L, 1L, new OrderStatusRequest(OrderStatus.DELIVERED));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThatThrownBy(() -> service.changeStatus("seller1", 1L, 1L, new OrderStatusRequest(OrderStatus.CANCELED)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS);
    }

    @Test
    void 판매자는_본인_상점의_주문만_다룰_수_있다() {
        order();
        Store other = Store.builder().name("다른가게").member(seller).build();
        ReflectionTestUtils.setField(other, "id", 2L);
        when(storeRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.getStoreOrder("seller2", 1L, 1L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_STORE_OWNER);
        assertThatThrownBy(() -> service.getStoreOrder("seller1", 2L, 1L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
    }
}
