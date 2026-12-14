package study.seunghyun.ecommerce.domain.review.dto;

import lombok.Builder;
import study.seunghyun.ecommerce.domain.review.domain.Review;

import java.time.Instant;

@Builder
public record ReviewResponse(Long id, String content, Long memberId, Long orderId, Instant createdAt) {

    public static ReviewResponse from(Review review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .content(review.getContent())
                .memberId(review.getMember().getId())
                .orderId(review.getOrder().getId())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
