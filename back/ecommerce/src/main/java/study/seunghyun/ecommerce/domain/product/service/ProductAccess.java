package study.seunghyun.ecommerce.domain.product.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

@Component
@RequiredArgsConstructor
public class ProductAccess {

    private final ProductRepository productRepository;
    private final StoreAccess storeAccess;

    // 다른 상점의 상품 id로 접근하는 것을 막기 위해 상품의 상점과 경로의 상점이 같은지 확인. 삭제(판매중지)된 상품은 없는 것으로 처리
    public Product requireOwnedProduct(String loginId, Long storeId, Long productId) {
        storeAccess.requireActiveOwnedStore(loginId, storeId);
        return productRepository.findById(productId)
                .filter(p -> p.getStore().getId().equals(storeId))
                .filter(Product::isOnSale)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    // 구매자 조회용: 비활성(삭제·탈퇴) 상점의 상품과 판매중지된 상품은 없는 상품으로 취급
    public Product requireActiveProduct(Long productId) {
        return productRepository.findById(productId)
                .filter(Product::isOnSale)
                .filter(p -> p.getStore().isActive())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
    }
}
