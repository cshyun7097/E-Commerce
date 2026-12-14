package study.seunghyun.ecommerce.domain.review.service;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.review.domain.Review;
import study.seunghyun.ecommerce.domain.review.dto.ReviewRequest;
import study.seunghyun.ecommerce.domain.review.dto.ReviewUpdateRequest;
import study.seunghyun.ecommerce.domain.review.repository.ReviewRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReviewServiceImplTest {

    ReviewRepository reviewRepository = mock(ReviewRepository.class);
    OrderRepository orderRepository = mock(OrderRepository.class);
    ReviewServiceImpl service = new ReviewServiceImpl(reviewRepository, orderRepository);

    Member buyer = Member.builder().name("구매자").phoneNumber("01012345678").address("서울")
            .loginId("buyer1").password("x").role(Role.BUYER).build();
    Member seller = Member.builder().name("판매자").phoneNumber("01012345678").address("서울")
            .loginId("seller1").password("x").role(Role.SELLER).build();
    Store store = Store.builder().name("옷가게").member(seller).build();
    Order order = Order.builder().address("서울").receiverName("홍길동").receiverPhone("01012345678")
            .member(buyer).store(store).build();

    {
        ReflectionTestUtils.setField(order, "id", 1L);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(reviewRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    void deliver() {
        order.getDelivery().changeStatus(DeliveryStatus.SHIPPING);
        order.getDelivery().changeStatus(DeliveryStatus.DELIVERED);
    }

    @Test
    void 배송완료된_본인_주문에_리뷰를_작성한다() {
        deliver();

        assertThat(service.create("buyer1", new ReviewRequest(1L, "좋아요")).content()).isEqualTo("좋아요");
    }

    @Test
    void 배송완료_전에는_리뷰를_작성할_수_없다() {
        assertThatThrownBy(() -> service.create("buyer1", new ReviewRequest(1L, "좋아요")))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS);
    }

    @Test
    void 남의_주문에는_리뷰를_작성할_수_없다() {
        deliver();

        assertThatThrownBy(() -> service.create("other", new ReviewRequest(1L, "좋아요")))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ORDER_NOT_FOUND);
    }

    @Test
    void 한_주문에_리뷰는_하나만_작성한다() {
        deliver();
        when(reviewRepository.existsByOrderId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.create("buyer1", new ReviewRequest(1L, "좋아요")))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_REVIEW);
    }

    @Test
    void 본인_리뷰만_수정_삭제할_수_있다() {
        Review review = Review.builder().content("좋아요").member(buyer).order(order).build();
        when(reviewRepository.findById(5L)).thenReturn(Optional.of(review));

        assertThat(service.update("buyer1", 5L, new ReviewUpdateRequest("별로")).content()).isEqualTo("별로");
        assertThatThrownBy(() -> service.delete("other", 5L)).isInstanceOf(BusinessException.class);
        verify(reviewRepository, never()).delete(any());

        service.delete("buyer1", 5L);
        verify(reviewRepository).delete(review);
    }
}
