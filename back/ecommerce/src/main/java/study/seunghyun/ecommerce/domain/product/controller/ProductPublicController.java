package study.seunghyun.ecommerce.domain.product.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.product.dto.ProductResponse;
import study.seunghyun.ecommerce.domain.product.service.ProductService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// 구매자용 조회. 로그인한 회원(BUYER, SELLER) 누구나 활성 상점의 판매중 상품을 볼 수 있음
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductPublicController {

    private final ProductService productService;

    // ?storeId=1&page=0&size=20 (최대 100), 최신 상품부터
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> list(@RequestParam Long storeId,
                                                                         @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getActiveProducts(storeId, pageable)));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductResponse>> get(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getActiveProduct(productId)));
    }
}
