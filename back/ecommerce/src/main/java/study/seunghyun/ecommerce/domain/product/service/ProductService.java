package study.seunghyun.ecommerce.domain.product.service;

import org.springframework.data.domain.Pageable;
import study.seunghyun.ecommerce.domain.product.dto.ProductRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductResponse;
import study.seunghyun.ecommerce.global.PageResponse;
import study.seunghyun.ecommerce.domain.product.dto.ProductUpdateRequest;

public interface ProductService {

    ProductResponse create(String loginId, Long storeId, ProductRequest request);

    ProductResponse get(String loginId, Long storeId, Long productId);

    ProductResponse update(String loginId, Long storeId, Long productId, ProductUpdateRequest request);

    PageResponse<ProductResponse> getProducts(String loginId, Long storeId, Pageable pageable);

    void delete(String loginId, Long storeId, Long productId);

    PageResponse<ProductResponse> search(Long storeId, String keyword, String category, String color, String size,
                                         Long minPrice, Long maxPrice, Pageable pageable);

    PageResponse<ProductResponse> getActiveProducts(Long storeId, Pageable pageable);

    ProductResponse getActiveProduct(Long productId);
}
