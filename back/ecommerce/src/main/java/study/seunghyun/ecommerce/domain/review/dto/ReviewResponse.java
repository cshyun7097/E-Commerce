package study.seunghyun.ecommerce.domain.review.dto;

import lombok.Builder;
import study.seunghyun.ecommerce.domain.review.domain.Review;

import java.time.Instant;

@Builder
public record ReviewResponse(Long id, String content, Long memberId, String memberName, Long orderId, Long productId,
                             String productName, Instant createdAt) {

    public static ReviewResponse from(Review review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .content(review.getContent())
                .memberId(review.getMember().getId())
                .memberName(mask(review.getMember().getName()))
                .orderId(review.getOrder().getId())
                .productId(review.getProduct().getId())
                .productName(review.getProduct().getName())
                .createdAt(review.getCreatedAt())
                .build();
    }

    // 로그인한 누구나 보는 정보라 이름은 첫 글자와 (3글자 이상이면) 마지막 글자만 노출: 홍길동 → 홍*동, 홍길 → 홍*
    static String mask(String name) {
        if (name.length() <= 1) {
            return "*";
        }
        if (name.length() == 2) {
            return name.charAt(0) + "*";
        }
        return name.charAt(0) + "*".repeat(name.length() - 2) + name.charAt(name.length() - 1);
    }
}
