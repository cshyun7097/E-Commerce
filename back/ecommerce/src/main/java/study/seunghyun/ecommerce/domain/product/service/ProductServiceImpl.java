package study.seunghyun.ecommerce.domain.product.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Locale;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductStatus;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.dto.ProductRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductResponse;
import study.seunghyun.ecommerce.domain.product.dto.ProductUpdateRequest;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;
import study.seunghyun.ecommerce.global.PageResponse;
import study.seunghyun.ecommerce.global.Paging;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final StoreAccess storeAccess;
    private final ProductAccess productAccess;

    @Override
    public ProductResponse create(String loginId, Long storeId, ProductRequest request) {
        Store store = storeAccess.requireActiveOwnedStore(loginId, storeId);
        if (productRepository.existsByStoreIdAndCode(storeId, request.code())) {
            throw new BusinessException(ErrorCode.DUPLICATE_PRODUCT_CODE);
        }
        Product product = Product.builder()
                .name(request.name())
                .category(request.category())
                .code(request.code())
                .description(request.description())
                .price(request.price())
                .store(store)
                .build();
        try {
            return ProductResponse.from(productRepository.save(product));
        } catch (DataIntegrityViolationException e) {
            // 동시 등록으로 existsByStoreIdAndCode 검사를 통과한 중복 코드 (store_id, code unique 제약)
            throw new BusinessException(ErrorCode.DUPLICATE_PRODUCT_CODE);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse get(String loginId, Long storeId, Long productId) {
        return ProductResponse.from(productAccess.requireOwnedProduct(loginId, storeId, productId));
    }

    @Override
    public ProductResponse update(String loginId, Long storeId, Long productId, ProductUpdateRequest request) {
        Product product = productAccess.requireOwnedProduct(loginId, storeId, productId);
        if (product.getVersion() != request.version()) {
            throw new BusinessException(ErrorCode.PRODUCT_VERSION_CONFLICT);
        }
        if (!product.getCode().equals(request.code()) && productRepository.existsByStoreIdAndCode(storeId, request.code())) {
            throw new BusinessException(ErrorCode.DUPLICATE_PRODUCT_CODE);
        }
        if (request.category() != null) {
            product.changeCategory(request.category());
        }
        product.update(request.name(), request.code(), request.description(), request.price());
        try {
            flushChanges();
        } catch (DataIntegrityViolationException e) {
            // 동시 수정으로 중복 검사를 통과한 중복 코드
            throw new BusinessException(ErrorCode.DUPLICATE_PRODUCT_CODE);
        }
        return ProductResponse.from(product);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getProducts(String loginId, Long storeId, Pageable pageable) {
        storeAccess.requireActiveOwnedStore(loginId, storeId);
        return findOnSale(storeId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getActiveProducts(Long storeId, Pageable pageable) {
        storeAccess.requireActiveStore(storeId);
        return findOnSale(storeId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getActiveProduct(Long productId) {
        return ProductResponse.from(productAccess.requireActiveProduct(productId));
    }

    @Override
    public void delete(String loginId, Long storeId, Long productId) {
        // 주문 기록이 상품을 참조하므로 실제 삭제 대신 판매중지
        productAccess.requireOwnedProduct(loginId, storeId, productId).stopSale();
        flushChanges();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(Long storeId, String keyword, String category, String color,
                                                 String size, Long minPrice, Long maxPrice, Pageable pageable) {
        if (storeId != null) {
            storeAccess.requireActiveStore(storeId);
        }
        long min = minPrice == null ? 0 : minPrice;
        long max = maxPrice == null ? Long.MAX_VALUE : maxPrice;
        if (min > max) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        String normalizedColor = ProductDetail.normalizeColor(color);
        String normalizedSize = size.strip().toUpperCase(Locale.ROOT);
        boolean byOption = !normalizedColor.isEmpty() || !normalizedSize.isEmpty() || minPrice != null || maxPrice != null;
        return PageResponse.from(productRepository.search(storeId, keyword.strip(), category.strip(), normalizedColor,
                normalizedSize, byOption, min, max, Paging.latestFirst(pageable)).map(ProductResponse::from));
    }

    private PageResponse<ProductResponse> findOnSale(Long storeId, Pageable pageable) {
        return PageResponse.from(productRepository.findByStoreIdAndStatus(storeId, ProductStatus.ON_SALE,
                Paging.latestFirst(pageable)).map(ProductResponse::from));
    }

    private void flushChanges() {
        try {
            productRepository.flush();
        } catch (OptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.PRODUCT_VERSION_CONFLICT);
        }
    }
}
