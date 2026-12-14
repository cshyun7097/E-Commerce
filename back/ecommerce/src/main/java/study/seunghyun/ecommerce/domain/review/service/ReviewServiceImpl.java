package study.seunghyun.ecommerce.domain.review.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.domain.OrderItem;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.service.ProductAccess;
import study.seunghyun.ecommerce.domain.review.domain.Review;
import study.seunghyun.ecommerce.domain.review.dto.ReviewRequest;
import study.seunghyun.ecommerce.domain.review.dto.ReviewResponse;
import study.seunghyun.ecommerce.domain.review.dto.ReviewUpdateRequest;
import study.seunghyun.ecommerce.domain.review.repository.ReviewRepository;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;
import study.seunghyun.ecommerce.global.PageResponse;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final ProductAccess productAccess;
    private final StoreAccess storeAccess;

    // 본인 주문이 배송완료된 뒤 그 주문의 상품에만 작성 가능. 남의 주문은 존재 여부도 숨기기 위해 NOT_FOUND
    @Override
    public ReviewResponse create(String loginId, ReviewRequest request) {
        Order order = orderRepository.findById(request.orderId())
                .filter(o -> o.isOrderedBy(loginId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        // 취소된 주문은 배송 현황이 없음(null)
        if (order.getDelivery() == null || order.getDelivery().getStatus() != DeliveryStatus.DELIVERED) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATUS);
        }
        Product product = order.getItems().stream()
                .map(OrderItem::getProduct)
                .filter(p -> p.getId().equals(request.productId()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_ITEM_NOT_FOUND));
        // 같은 상품을 여러 번 구매해도 리뷰는 하나
        if (reviewRepository.existsByMemberIdAndProductId(order.getMember().getId(), product.getId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_REVIEW);
        }
        Review review = Review.builder()
                .content(request.content())
                .member(order.getMember())
                .order(order)
                .product(product)
                .build();
        try {
            return ReviewResponse.from(reviewRepository.saveAndFlush(review));
        } catch (DataIntegrityViolationException e) {
            // 동시 작성으로 existsByMemberIdAndProductId 검사를 통과한 중복 리뷰 (member_id, product_id unique 제약)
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

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> getAll(Pageable pageable) {
        return PageResponse.from(reviewRepository.findAll(latestFirst(pageable)).map(ReviewResponse::from));
    }

    // 판매중지 상품, 비활성 상점의 상품은 없는 상품으로 취급
    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> getProductReviews(Long productId, Pageable pageable) {
        productAccess.requireActiveProduct(productId);
        return PageResponse.from(reviewRepository.findByProductId(productId, latestFirst(pageable)).map(ReviewResponse::from));
    }

    // 판매자는 본인 상점 상품에 달린 리뷰만
    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> getStoreReviews(String loginId, Long storeId, Pageable pageable) {
        storeAccess.requireActiveOwnedStore(loginId, storeId);
        return PageResponse.from(reviewRepository.findByProductStoreId(storeId, latestFirst(pageable)).map(ReviewResponse::from));
    }

    // 다른 목록과 같이 클라이언트 sort 값은 무시하고 최신순 고정
    private static Pageable latestFirst(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "id"));
    }

    private Review getMyReview(String loginId, Long reviewId) {
        return reviewRepository.findById(reviewId)
                .filter(r -> r.isWrittenBy(loginId))
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));
    }
}
