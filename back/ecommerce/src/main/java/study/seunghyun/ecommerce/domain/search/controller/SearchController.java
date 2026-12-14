package study.seunghyun.ecommerce.domain.search.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import study.seunghyun.ecommerce.domain.search.document.ProductDocument;
import study.seunghyun.ecommerce.domain.search.service.ProductSearchService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// 로그인한 회원 누구나 (SecurityConfig anyRequest().authenticated())
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final ProductSearchService productSearchService;

    // ?keyword=셔츠&page=0&size=20 (최대 100). 상품명 또는 상점명에 일치하는 판매중 상품
    @GetMapping("/products")
    public ResponseEntity<ApiResponse<PageResponse<ProductDocument>>> searchProducts(
            @RequestParam String keyword, @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(productSearchService.search(keyword, pageable)));
    }
}
