package study.seunghyun.ecommerce.domain.product.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailResponse;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailUpdateRequest;
import study.seunghyun.ecommerce.domain.product.service.ProductDetailService;
import study.seunghyun.ecommerce.global.ApiResponse;

import java.util.List;

// /api/stores/** 하위라 SELLER만 접근 가능 (SecurityConfig). 본인 상점 상품의 상세정보만 (ProductDetailServiceImpl)
@RestController
@RequestMapping("/api/stores/{storeId}/products/{productId}/details")
@RequiredArgsConstructor
public class ProductDetailController {

    private final ProductDetailService productDetailService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductDetailResponse>>> list(Authentication authentication,
                                                                       @PathVariable Long storeId,
                                                                       @PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.ok(productDetailService.getDetails(authentication.getName(), storeId, productId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductDetailResponse>> create(Authentication authentication,
                                                                     @PathVariable Long storeId,
                                                                     @PathVariable Long productId,
                                                                     @RequestBody @Valid ProductDetailRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(productDetailService.create(authentication.getName(), storeId, productId, request)));
    }

    @GetMapping("/{detailId}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> get(Authentication authentication,
                                                                  @PathVariable Long storeId,
                                                                  @PathVariable Long productId,
                                                                  @PathVariable Long detailId) {
        return ResponseEntity.ok(ApiResponse.ok(productDetailService.get(authentication.getName(), storeId, productId, detailId)));
    }

    @PutMapping("/{detailId}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> update(Authentication authentication,
                                                                     @PathVariable Long storeId,
                                                                     @PathVariable Long productId,
                                                                     @PathVariable Long detailId,
                                                                     @RequestBody @Valid ProductDetailUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(productDetailService.update(authentication.getName(), storeId, productId, detailId, request)));
    }

    @DeleteMapping("/{detailId}")
    public ResponseEntity<ApiResponse<Void>> delete(Authentication authentication,
                                                    @PathVariable Long storeId,
                                                    @PathVariable Long productId,
                                                    @PathVariable Long detailId) {
        productDetailService.delete(authentication.getName(), storeId, productId, detailId);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
