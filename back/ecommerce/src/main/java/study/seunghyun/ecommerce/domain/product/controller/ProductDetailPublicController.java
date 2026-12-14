package study.seunghyun.ecommerce.domain.product.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailResponse;
import study.seunghyun.ecommerce.domain.product.service.ProductDetailService;
import study.seunghyun.ecommerce.global.ApiResponse;

import java.util.List;

// 구매자용 조회. 로그인한 회원(BUYER, SELLER) 누구나 활성 상점 상품의 상세정보를 볼 수 있음
@RestController
@RequestMapping("/api/products/{productId}/details")
@RequiredArgsConstructor
public class ProductDetailPublicController {

    private final ProductDetailService productDetailService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductDetailResponse>>> list(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.ok(productDetailService.getActiveProductDetails(productId)));
    }
}
