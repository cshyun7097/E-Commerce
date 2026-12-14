package study.seunghyun.ecommerce.domain.review.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import study.seunghyun.ecommerce.domain.review.dto.ReviewResponse;
import study.seunghyun.ecommerce.domain.review.service.ReviewService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// /api/stores/** 하위라 SELLER만 접근 가능 (SecurityConfig). 본인 상점 상품의 리뷰만 (ReviewServiceImpl)
@RestController
@RequestMapping("/api/stores/{storeId}/reviews")
@RequiredArgsConstructor
public class StoreReviewController {

    private final ReviewService reviewService;

    // ?page=0&size=20 (최대 100), 최신 리뷰부터
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> list(Authentication authentication,
                                                                        @PathVariable Long storeId,
                                                                        @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.getStoreReviews(authentication.getName(), storeId, pageable)));
    }
}
