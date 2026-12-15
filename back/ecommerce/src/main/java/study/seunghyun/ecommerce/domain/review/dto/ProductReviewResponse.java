package study.seunghyun.ecommerce.domain.review.dto;

import study.seunghyun.ecommerce.domain.review.domain.Review;

import java.time.Instant;

public record ProductReviewResponse(Long id, String content, String memberName, Long productId,
                                    String productName, Instant createdAt) {

    public static ProductReviewResponse from(Review review) {
        return new ProductReviewResponse(review.getId(), review.getContent(),
                ReviewResponse.mask(review.getMember().getName()), review.getProduct().getId(),
                review.getProduct().getName(), review.getCreatedAt());
    }
}
