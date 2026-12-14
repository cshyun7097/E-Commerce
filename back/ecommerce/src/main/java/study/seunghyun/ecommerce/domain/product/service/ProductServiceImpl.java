package study.seunghyun.ecommerce.domain.product.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductStatus;
import study.seunghyun.ecommerce.domain.product.dto.ProductRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductResponse;
import study.seunghyun.ecommerce.domain.product.dto.ProductUpdateRequest;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;
import study.seunghyun.ecommerce.global.PageResponse;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final StoreAccess storeAccess;

    @Override
    public ProductResponse create(String loginId, Long storeId, ProductRequest request) {
        Store store = storeAccess.requireActiveOwnedStore(loginId, storeId);
        if (productRepository.existsByStoreIdAndCode(storeId, request.code())) {
            throw new BusinessException(ErrorCode.DUPLICATE_PRODUCT_CODE);
        }
        Product product = Product.builder()
                .name(request.name())
                .code(request.code())
                .description(request.description())
                .price(request.price())
                .stock(request.stock())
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
        return ProductResponse.from(getOwnedProduct(loginId, storeId, productId));
    }

    @Override
    public ProductResponse update(String loginId, Long storeId, Long productId, ProductUpdateRequest request) {
        Product product = getOwnedProduct(loginId, storeId, productId);
        if (product.getVersion() != request.version()) {
            throw new BusinessException(ErrorCode.PRODUCT_VERSION_CONFLICT);
        }
        if (!product.getCode().equals(request.code()) && productRepository.existsByStoreIdAndCode(storeId, request.code())) {
            throw new BusinessException(ErrorCode.DUPLICATE_PRODUCT_CODE);
        }
        product.update(request.name(), request.code(), request.description(), request.price(), request.stock());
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
        // 상점 목록과 같이 클라이언트 sort 값은 무시하고 최신순 고정
        Pageable latestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.from(productRepository.findByStoreIdAndStatus(storeId, ProductStatus.ON_SALE, latestFirst).map(ProductResponse::from));
    }

    @Override
    public void delete(String loginId, Long storeId, Long productId) {
        getOwnedProduct(loginId, storeId, productId).stopSale();
        flushChanges();
    }

    private void flushChanges() {
        try {
            productRepository.flush();
        } catch (OptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.PRODUCT_VERSION_CONFLICT);
        }
    }

    // 다른 상점의 상품 id로 접근하는 것을 막기 위해 상품의 상점과 경로의 상점이 같은지 확인. 삭제(판매중지)된 상품은 없는 것으로 처리
    private Product getOwnedProduct(String loginId, Long storeId, Long productId) {
        storeAccess.requireActiveOwnedStore(loginId, storeId);
        return productRepository.findById(productId)
                .filter(p -> p.getStore().getId().equals(storeId))
                .filter(Product::isOnSale)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
    }
}
