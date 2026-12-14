package study.seunghyun.ecommerce.domain.review.service;

import study.seunghyun.ecommerce.domain.review.dto.ReviewRequest;
import study.seunghyun.ecommerce.domain.review.dto.ReviewResponse;
import study.seunghyun.ecommerce.domain.review.dto.ReviewUpdateRequest;

public interface ReviewService {

    ReviewResponse create(String loginId, ReviewRequest request);

    ReviewResponse update(String loginId, Long reviewId, ReviewUpdateRequest request);

    void delete(String loginId, Long reviewId);
}
