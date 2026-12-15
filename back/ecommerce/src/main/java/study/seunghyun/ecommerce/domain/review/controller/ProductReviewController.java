package study.seunghyun.ecommerce.domain.review.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import study.seunghyun.ecommerce.domain.review.dto.ProductReviewResponse;
import study.seunghyun.ecommerce.domain.review.service.ReviewService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

@RestController
@RequestMapping("/api/products/{productId}/reviews")
@RequiredArgsConstructor
public class ProductReviewController {

    private final ReviewService reviewService;

    // ?page=0&size=20 (최대 100), 최신 리뷰부터
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProductReviewResponse>>> list(@PathVariable Long productId,
                                                                        @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.getProductReviews(productId, pageable)));
    }
}
