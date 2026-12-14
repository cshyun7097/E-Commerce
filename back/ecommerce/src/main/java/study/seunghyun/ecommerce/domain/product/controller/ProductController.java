package study.seunghyun.ecommerce.domain.product.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.product.dto.ProductRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductResponse;
import study.seunghyun.ecommerce.domain.product.dto.ProductUpdateRequest;
import study.seunghyun.ecommerce.domain.product.service.ProductService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// /api/stores/** 하위라 SELLER만 접근 가능 (SecurityConfig). 조회도 본인 상점의 상품만 (ProductServiceImpl)
@RestController
@RequestMapping("/api/stores/{storeId}/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // ?page=0&size=20 (최대 100), 최신 상품부터 (정렬은 서버 고정)
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> list(Authentication authentication,
                                                                         @PathVariable Long storeId,
                                                                         @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getProducts(authentication.getName(), storeId, pageable)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductResponse>> create(Authentication authentication,
                                                               @PathVariable Long storeId,
                                                               @RequestBody @Valid ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(productService.create(authentication.getName(), storeId, request)));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductResponse>> get(Authentication authentication,
                                                            @PathVariable Long storeId,
                                                            @PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.ok(productService.get(authentication.getName(), storeId, productId)));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductResponse>> update(Authentication authentication,
                                                               @PathVariable Long storeId,
                                                               @PathVariable Long productId,
                                                               @RequestBody @Valid ProductUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(productService.update(authentication.getName(), storeId, productId, request)));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<ApiResponse<Void>> delete(Authentication authentication,
                                                    @PathVariable Long storeId,
                                                    @PathVariable Long productId) {
        productService.delete(authentication.getName(), storeId, productId);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
