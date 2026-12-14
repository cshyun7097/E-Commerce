package study.seunghyun.ecommerce.domain.review.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.review.dto.ReviewRequest;
import study.seunghyun.ecommerce.domain.review.dto.ReviewResponse;
import study.seunghyun.ecommerce.domain.review.dto.ReviewUpdateRequest;
import study.seunghyun.ecommerce.domain.review.service.ReviewService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// BUYER 전용 (SecurityConfig). 본인 리뷰만 수정·삭제 가능 (ReviewServiceImpl)
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    // 전체 리뷰. ?page=0&size=20 (최대 100), 최신 리뷰부터
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> list(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.getAll(pageable)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReviewResponse>> create(Authentication authentication,
                                                              @RequestBody @Valid ReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.create(authentication.getName(), request)));
    }

    @PutMapping("/{reviewId}")
    public ResponseEntity<ApiResponse<ReviewResponse>> update(Authentication authentication,
                                                              @PathVariable Long reviewId,
                                                              @RequestBody @Valid ReviewUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(reviewService.update(authentication.getName(), reviewId, request)));
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<ApiResponse<Void>> delete(Authentication authentication, @PathVariable Long reviewId) {
        reviewService.delete(authentication.getName(), reviewId);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
