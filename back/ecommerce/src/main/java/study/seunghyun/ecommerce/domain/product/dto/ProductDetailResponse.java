package study.seunghyun.ecommerce.domain.product.dto;

import lombok.Builder;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;

@Builder
public record ProductDetailResponse(Long id, String size, int stock, long price, Long productId, long version) {

    public static ProductDetailResponse from(ProductDetail detail) {
        return ProductDetailResponse.builder()
                .id(detail.getId())
                .size(detail.getSize())
                .stock(detail.getStock())
                .price(detail.getPrice())
                .productId(detail.getProduct().getId())
                .version(detail.getVersion())
                .build();
    }
}
