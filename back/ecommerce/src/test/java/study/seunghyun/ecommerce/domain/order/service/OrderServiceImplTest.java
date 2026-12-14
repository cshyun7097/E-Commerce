package study.seunghyun.ecommerce.domain.order.service;

import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.domain.OrderStatus;
import study.seunghyun.ecommerce.domain.order.dto.*;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.repository.ProductDetailRepository;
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
    ProductDetailRepository productDetailRepository = mock(ProductDetailRepository.class);
    StoreRepository storeRepository = mock(StoreRepository.class);
    OrderServiceImpl service = new OrderServiceImpl(orderRepository, memberRepository, productDetailRepository,
            new StoreAccess(storeRepository));

    Member buyer = Member.builder().name("구매자").phoneNumber("01012345678").address("서울 집")
            .loginId("buyer1").password("x").role(Role.BUYER).build();
    Member seller = Member.builder().name("판매자").phoneNumber("01012345678").address("서울")
            .loginId("seller1").password("x").role(Role.SELLER).build();
    Store store = Store.builder().name("옷가게").member(seller).build();
    Product shirt = Product.builder().name("셔츠").code("SH-001").price(9000L).store(store).build();
    Product pants = Product.builder().name("바지").code("PT-001").price(20000L).store(store).build();
    ProductDetail shirtM = ProductDetail.builder().size("M").stock(5).price(10000L).product(shirt).build();
    ProductDetail pantsL = ProductDetail.builder().size("L").stock(5).price(20000L).product(pants).build();

    OrderUpdateRequest updateRequest = new OrderUpdateRequest("부산", "김철수", "010-9999-8888");

    {
        ReflectionTestUtils.setField(store, "id", 1L);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(memberRepository.findByLoginId("buyer1")).thenReturn(Optional.of(buyer));
        ReflectionTestUtils.setField(shirtM, "id", 10L);
        ReflectionTestUtils.setField(pantsL, "id", 20L);
        when(productDetailRepository.findById(10L)).thenReturn(Optional.of(shirtM));
        when(productDetailRepository.findById(20L)).thenReturn(Optional.of(pantsL));
        // 재고 차감은 DB 조건부 UPDATE라 여기서는 5개까지만 성공하도록 흉내
        when(productDetailRepository.decreaseStock(anyLong(), anyInt()))
                .thenAnswer(inv -> (int) inv.getArgument(1) <= 5 ? 1 : 0);
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    OrderRequest request(Integer shirtQuantity, String address) {
        return OrderRequest.builder()
                .items(List.of(new OrderItemRequest(10L, shirtQuantity), new OrderItemRequest(20L, 1)))
                .address(address).receiverName("홍길동").receiverPhone("010-1234-5678").build();
    }

    Order order() {
        Order order = Order.builder().address("서울").receiverName("홍길동").receiverPhone("01012345678")
                .member(buyer).store(store).build();
        order.addItem(shirtM, 2);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        return order;
    }

    @Test
    void 주문하면_서버가_사이즈별_가격으로_합계를_계산하고_사이즈_재고를_차감한다() {
        OrderResponse response = service.create("buyer1", request(2, "부산"));

        // 상품 대표가(9000)가 아니라 사이즈 가격(10000)으로 계산
        assertThat(response.totalPrice()).isEqualTo(10000L * 2 + 20000L);
        assertThat(response.items()).extracting(OrderItemResponse::productName).containsExactly("셔츠", "바지");
        assertThat(response.items()).extracting(OrderItemResponse::size).containsExactly("M", "L");
        assertThat(response.status()).isEqualTo(OrderStatus.ORDERED);
        assertThat(response.deliveryStatus()).isEqualTo(DeliveryStatus.READY);
        assertThat(response.receiverPhone()).isEqualTo("01012345678");
        verify(productDetailRepository).decreaseStock(10L, 2);
        verify(productDetailRepository).decreaseStock(20L, 1);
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
        Product hat = Product.builder().name("모자").code("HT-001").price(5000L).store(other).build();
        when(productDetailRepository.findById(20L)).thenReturn(Optional.of(
                ProductDetail.builder().size("F").stock(5).price(5000L).product(hat).build()));

        assertThatThrownBy(() -> service.create("buyer1", request(1, null)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_MULTIPLE_STORES);
        verify(productDetailRepository, never()).decreaseStock(anyLong(), anyInt());
    }

    @Test
    void 탈퇴한_구매자는_주문을_수정하거나_취소할_수_없다() {
        order();
        buyer.withdraw();

        assertThatThrownBy(() -> service.update("buyer1", 1L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ALREADY_WITHDRAWN);
        assertThatThrownBy(() -> service.cancel("buyer1", 1L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ALREADY_WITHDRAWN);
        verify(productDetailRepository, never()).increaseStock(anyLong(), anyInt());
    }

    @Test
    void 판매자의_배송_처리와_취소가_동시에_일어나면_배송_충돌로_응답한다() {
        order();
        doThrow(new ObjectOptimisticLockingFailureException("Delivery", 1L)).when(orderRepository).flush();

        assertThatThrownBy(() -> service.cancel("buyer1", 1L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DELIVERY_VERSION_CONFLICT);
    }

    @Test
    void 배송_전에는_배송지를_수정할_수_있고_배송이_시작되면_수정할_수_없다() {
        Order order = order();

        service.update("buyer1", 1L, updateRequest);
        assertThat(order.getAddress()).isEqualTo("부산");

        order.getDelivery().changeStatus(DeliveryStatus.SHIPPING);
        assertThatThrownBy(() -> service.update("buyer1", 1L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS);
        assertThatThrownBy(() -> service.cancel("buyer1", 1L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS);
    }

    @Test
    void 취소하면_재고를_되돌리고_배송_현황은_삭제하고_주문_기록은_남긴다() {
        Order order = order();

        service.cancel("buyer1", 1L);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELED);
        assertThat(order.getDelivery()).isNull();
        verify(productDetailRepository).increaseStock(10L, 2);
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
