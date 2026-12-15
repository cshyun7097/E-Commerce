package study.seunghyun.ecommerce.domain.review.service;

import org.springframework.data.domain.Pageable;
import study.seunghyun.ecommerce.domain.review.dto.ReviewRequest;
import study.seunghyun.ecommerce.domain.review.dto.ProductReviewResponse;
import study.seunghyun.ecommerce.domain.review.dto.ReviewResponse;
import study.seunghyun.ecommerce.domain.review.dto.ReviewUpdateRequest;
import study.seunghyun.ecommerce.global.PageResponse;

public interface ReviewService {

    ReviewResponse create(String loginId, ReviewRequest request);

    ReviewResponse update(String loginId, Long reviewId, ReviewUpdateRequest request);

    void delete(String loginId, Long reviewId);

    PageResponse<ReviewResponse> getAll(Pageable pageable);

    PageResponse<ProductReviewResponse> getProductReviews(Long productId, Pageable pageable);

    PageResponse<ReviewResponse> getStoreReviews(String loginId, Long storeId, Pageable pageable);
}
