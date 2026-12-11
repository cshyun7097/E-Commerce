package study.seunghyun.ecommerce.domain.product.service;

import study.seunghyun.ecommerce.domain.product.dto.ProductDetailRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailResponse;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailUpdateRequest;

import java.util.List;

public interface ProductDetailService {

    ProductDetailResponse create(String loginId, Long storeId, Long productId, ProductDetailRequest request);

    List<ProductDetailResponse> getDetails(String loginId, Long storeId, Long productId);

    ProductDetailResponse get(String loginId, Long storeId, Long productId, Long detailId);

    ProductDetailResponse update(String loginId, Long storeId, Long productId, Long detailId, ProductDetailUpdateRequest request);

    void delete(String loginId, Long storeId, Long productId, Long detailId);

    List<ProductDetailResponse> getActiveProductDetails(Long productId);
}
