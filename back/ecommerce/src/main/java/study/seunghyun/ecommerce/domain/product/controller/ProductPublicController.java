package study.seunghyun.ecommerce.domain.product.controller;

import lombok.RequiredArgsConstructor;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.product.dto.ProductResponse;
import study.seunghyun.ecommerce.domain.product.service.ProductService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// 활성 상점의 판매중 상품을 공개한다.
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductPublicController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> list(
            @RequestParam(required = false) @Positive Long storeId,
            @RequestParam(defaultValue = "") @Size(max = 100) String keyword,
            @RequestParam(defaultValue = "") @Size(max = 50) String category,
            @RequestParam(defaultValue = "") @Size(max = 40) String color,
            @RequestParam(name = "optionSize", defaultValue = "") @Size(max = 20) String size,
            @RequestParam(required = false) @PositiveOrZero Long minPrice,
            @RequestParam(required = false) @PositiveOrZero Long maxPrice,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                productService.search(storeId, keyword, category, color, size, minPrice, maxPrice, pageable)));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ApiResponse<ProductResponse>> get(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getActiveProduct(productId)));
    }
}
