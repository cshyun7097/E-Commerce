package study.seunghyun.ecommerce.domain.product.dto;

import lombok.Builder;
import study.seunghyun.ecommerce.domain.product.domain.GarmentMeasurements;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;

@Builder
public record ProductDetailResponse(Long id, String size, int stock, long price, Long productId, long version, String color,
                                    GarmentMeasurements measurements) {

    public static ProductDetailResponse from(ProductDetail detail) {
        return ProductDetailResponse.builder()
                .id(detail.getId())
                .size(detail.getSize())
                .color(detail.getColor())
                .measurements(detail.getMeasurements())
                .stock(detail.getStock())
                .price(detail.getPrice())
                .productId(detail.getProduct().getId())
                .version(detail.getVersion())
                .build();
    }
}
