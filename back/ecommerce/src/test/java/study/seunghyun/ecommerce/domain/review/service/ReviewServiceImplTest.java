package study.seunghyun.ecommerce.domain.review.service;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.product.service.ProductAccess;
import study.seunghyun.ecommerce.domain.review.domain.Review;
import study.seunghyun.ecommerce.domain.review.dto.ReviewRequest;
import study.seunghyun.ecommerce.domain.review.dto.ReviewUpdateRequest;
import study.seunghyun.ecommerce.domain.review.repository.ReviewRepository;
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

class ReviewServiceImplTest {

    ReviewRepository reviewRepository = mock(ReviewRepository.class);
    OrderRepository orderRepository = mock(OrderRepository.class);
    ProductRepository productRepository = mock(ProductRepository.class);
    StoreRepository storeRepository = mock(StoreRepository.class);
    StoreAccess storeAccess = new StoreAccess(storeRepository);
    ReviewServiceImpl service = new ReviewServiceImpl(reviewRepository, orderRepository,
            new ProductAccess(productRepository, storeAccess), storeAccess);

    Member buyer = Member.builder().name("구매자").phoneNumber("01012345678").address("서울")
            .loginId("buyer1").password("x").role(Role.BUYER).build();
    Member seller = Member.builder().name("판매자").phoneNumber("01012345678").address("서울")
            .loginId("seller1").password("x").role(Role.SELLER).build();
    Store store = Store.builder().name("옷가게").member(seller).build();
    Order order = Order.builder().address("서울").receiverName("홍길동").receiverPhone("01012345678")
            .member(buyer).store(store).build();
    Product shirt = Product.builder().name("셔츠").code("SH-001").price(10000L).store(store).build();
    Product pants = Product.builder().name("바지").code("PT-001").price(20000L).store(store).build();

    {
        ReflectionTestUtils.setField(buyer, "id", 7L);
        ReflectionTestUtils.setField(shirt, "id", 10L);
        ReflectionTestUtils.setField(pants, "id", 20L);
        ReflectionTestUtils.setField(order, "id", 1L);
        ReflectionTestUtils.setField(store, "id", 1L);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(productRepository.findById(10L)).thenReturn(Optional.of(shirt));
        order.addItem(ProductDetail.builder().size("M").stock(5).price(10000L).product(shirt).build(), 1);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(reviewRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    void deliver() {
        order.getDelivery().changeStatus(DeliveryStatus.SHIPPING);
        order.getDelivery().changeStatus(DeliveryStatus.DELIVERED);
    }

    ReviewRequest request(Long productId) {
        return new ReviewRequest(1L, productId, "좋아요");
    }

    @Test
    void 배송완료된_본인_주문의_상품에_리뷰를_작성한다() {
        deliver();

        var response = service.create("buyer1", request(10L));
        assertThat(response.content()).isEqualTo("좋아요");
        assertThat(response.productId()).isEqualTo(10L);
        assertThat(response.memberName()).isEqualTo("구*자");
        assertThat(response.productName()).isEqualTo("셔츠");
    }

    @Test
    void 주문에_없는_상품에는_리뷰를_작성할_수_없다() {
        deliver();

        assertThatThrownBy(() -> service.create("buyer1", request(20L)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_ITEM_NOT_FOUND);
    }

    @Test
    void 배송완료_전에는_리뷰를_작성할_수_없다() {
        assertThatThrownBy(() -> service.create("buyer1", request(10L)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS);
    }

    @Test
    void 남의_주문에는_리뷰를_작성할_수_없다() {
        deliver();

        assertThatThrownBy(() -> service.create("other", request(10L)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
    }

    @Test
    void 이미_리뷰를_작성한_상품에는_다시_작성할_수_없다() {
        deliver();
        when(reviewRepository.existsByMemberIdAndProductId(7L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> service.create("buyer1", request(10L)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_REVIEW);
    }

    @Test
    void 본인_리뷰만_수정_삭제할_수_있다() {
        Review review = review();
        when(reviewRepository.findById(5L)).thenReturn(Optional.of(review));

        assertThat(service.update("buyer1", 5L, new ReviewUpdateRequest("별로")).content()).isEqualTo("별로");
        assertThatThrownBy(() -> service.delete("other", 5L)).isInstanceOf(BusinessException.class);
        verify(reviewRepository, never()).delete(any());

        service.delete("buyer1", 5L);
        verify(reviewRepository).delete(review);
    }

    Review review() {
        return Review.builder().content("좋아요").member(buyer).order(order).product(shirt).build();
    }

    Pageable latestFirst = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));

    @Test
    void 전체_리뷰와_상품별_리뷰를_최신순으로_조회하고_클라이언트_정렬은_무시한다() {
        when(reviewRepository.findAll(latestFirst)).thenReturn(new PageImpl<>(List.of(review())));
        when(reviewRepository.findByProductId(10L, latestFirst)).thenReturn(new PageImpl<>(List.of(review())));
        Pageable byContent = PageRequest.of(0, 20, Sort.by("content"));

        assertThat(service.getAll(byContent).content()).hasSize(1);
        assertThat(service.getProductReviews(10L, byContent).content()).extracting("content").containsExactly("좋아요");
    }

    @Test
    void 판매중지된_상품의_리뷰는_조회할_수_없다() {
        shirt.stopSale();

        assertThatThrownBy(() -> service.getProductReviews(10L, latestFirst))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
    }

    @Test
    void 판매자는_본인_상점_상품의_리뷰만_조회한다() {
        when(reviewRepository.findByProductStoreId(1L, latestFirst)).thenReturn(new PageImpl<>(List.of(review())));

        assertThat(service.getStoreReviews("seller1", 1L, latestFirst).content()).hasSize(1);
        assertThatThrownBy(() -> service.getStoreReviews("seller2", 1L, latestFirst))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_STORE_OWNER);
    }

    @Test
    void 탈퇴한_구매자는_리뷰를_작성_수정_삭제할_수_없다() {
        deliver();
        Review review = Review.builder().content("좋아요").member(buyer).order(order).product(shirt).build();
        when(reviewRepository.findById(5L)).thenReturn(Optional.of(review));
        buyer.withdraw();

        assertThatThrownBy(() -> service.create("buyer1", request(10L)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ALREADY_WITHDRAWN);
        assertThatThrownBy(() -> service.update("buyer1", 5L, new ReviewUpdateRequest("수정")))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ALREADY_WITHDRAWN);
        assertThatThrownBy(() -> service.delete("buyer1", 5L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ALREADY_WITHDRAWN);
        verify(reviewRepository, never()).delete(any());
    }
}
