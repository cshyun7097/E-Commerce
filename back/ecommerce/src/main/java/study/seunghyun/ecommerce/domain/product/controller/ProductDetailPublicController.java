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

// 판매 중인 상품의 옵션과 실측 정보를 공개한다.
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
