package study.seunghyun.ecommerce.domain.review.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.review.domain.Review;
import study.seunghyun.ecommerce.domain.review.dto.ReviewRequest;
import study.seunghyun.ecommerce.domain.review.dto.ReviewResponse;
import study.seunghyun.ecommerce.domain.review.dto.ReviewUpdateRequest;
import study.seunghyun.ecommerce.domain.review.repository.ReviewRepository;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;

    // 본인 주문이 배송완료된 뒤에만 작성 가능. 남의 주문은 존재 여부도 숨기기 위해 NOT_FOUND
    @Override
    public ReviewResponse create(String loginId, ReviewRequest request) {
        Order order = orderRepository.findById(request.orderId())
                .filter(o -> o.isOrderedBy(loginId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        // 취소된 주문은 배송 현황이 없음(null)
        if (order.getDelivery() == null || order.getDelivery().getStatus() != DeliveryStatus.DELIVERED) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATUS);
        }
        if (reviewRepository.existsByOrderId(order.getId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_REVIEW);
        }
        Review review = Review.builder()
                .content(request.content())
                .member(order.getMember())
                .order(order)
                .build();
        try {
            return ReviewResponse.from(reviewRepository.saveAndFlush(review));
        } catch (DataIntegrityViolationException e) {
            // 동시 작성으로 existsByOrderId 검사를 통과한 중복 리뷰 (order_id unique 제약)
            throw new BusinessException(ErrorCode.DUPLICATE_REVIEW);
        }
    }

    @Override
    public ReviewResponse update(String loginId, Long reviewId, ReviewUpdateRequest request) {
        Review review = getMyReview(loginId, reviewId);
        review.changeContent(request.content());
        return ReviewResponse.from(review);
    }

    @Override
    public void delete(String loginId, Long reviewId) {
        reviewRepository.delete(getMyReview(loginId, reviewId));
    }

    private Review getMyReview(String loginId, Long reviewId) {
        return reviewRepository.findById(reviewId)
                .filter(r -> r.isWrittenBy(loginId))
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));
    }
}
