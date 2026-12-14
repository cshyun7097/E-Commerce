package study.seunghyun.ecommerce.domain.product.dto;

import lombok.Builder;
import study.seunghyun.ecommerce.domain.product.domain.Product;

@Builder
public record ProductResponse(Long id, String name, String code, String description, long price,
                              Long storeId, long version, String category) {

    public static ProductResponse from(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .category(product.getCategory())
                .code(product.getCode())
                .description(product.getDescription())
                .price(product.getPrice())
                .storeId(product.getStore().getId())
                .version(product.getVersion())
                .build();
    }
}
