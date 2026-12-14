package study.seunghyun.ecommerce.domain.product.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailResponse;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailUpdateRequest;
import study.seunghyun.ecommerce.domain.product.repository.ProductDetailRepository;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductDetailServiceImpl implements ProductDetailService {

    private static final String OPTION_UNIQUE_CONSTRAINT = "uk_product_detail_product_id_size";

    private final ProductDetailRepository productDetailRepository;
    private final ProductAccess productAccess;

    @Override
    public ProductDetailResponse create(String loginId, Long storeId, Long productId, ProductDetailRequest request) {
        ProductDetail detail = ProductDetail.builder()
                .size(request.size())
                .color(request.color())
                .measurements(request.measurements())
                .stock(request.stock())
                .price(request.price())
                .product(productAccess.requireOwnedProduct(loginId, storeId, productId))
                .build();
        try {
            // IDENTITY 전략이라 save 시점에 insert 되어 (product_id, color, size) 중복이 여기서 잡힘
            return ProductDetailResponse.from(productDetailRepository.save(detail));
        } catch (DataIntegrityViolationException e) {
            throw translate(e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDetailResponse> getDetails(String loginId, Long storeId, Long productId) {
        productAccess.requireOwnedProduct(loginId, storeId, productId);
        return findDetails(productId);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetailResponse get(String loginId, Long storeId, Long productId, Long detailId) {
        return ProductDetailResponse.from(getOwnedDetail(loginId, storeId, productId, detailId));
    }

    @Override
    public ProductDetailResponse update(String loginId, Long storeId, Long productId, Long detailId,
                                        ProductDetailUpdateRequest request) {
        ProductDetail detail = getOwnedDetail(loginId, storeId, productId, detailId);
        if (detail.getVersion() != request.version()) {
            throw new BusinessException(ErrorCode.PRODUCT_DETAIL_VERSION_CONFLICT);
        }
        detail.update(request.size(), request.stock(), request.price());
        if (request.color() != null || request.measurements() != null) {
            detail.updateOption(request.color() == null ? detail.getColor() : request.color(),
                    request.measurements() == null ? detail.getMeasurements() : request.measurements());
        }
        try {
            productDetailRepository.flush();
        } catch (OptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.PRODUCT_DETAIL_VERSION_CONFLICT);
        } catch (DataIntegrityViolationException e) {
            throw translate(e);
        }
        return ProductDetailResponse.from(detail);
    }

    @Override
    public void delete(String loginId, Long storeId, Long productId, Long detailId) {
        ProductDetail detail = getOwnedDetail(loginId, storeId, productId, detailId);
        try {
            productDetailRepository.delete(detail);
            productDetailRepository.flush();
        } catch (OptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.PRODUCT_DETAIL_VERSION_CONFLICT);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDetailResponse> getActiveProductDetails(Long productId) {
        productAccess.requireActiveProduct(productId);
        return findDetails(productId);
    }

    private List<ProductDetailResponse> findDetails(Long productId) {
        return productDetailRepository.findByProductIdOrderByIdAsc(productId).stream()
                .map(ProductDetailResponse::from)
                .toList();
    }

    // 옵션 조합의 유니크 위반만 중복으로 응답. 그 외(예: 동시 삭제된 상품의 FK 위반)는 원래 예외 그대로
    private RuntimeException translate(DataIntegrityViolationException e) {
        String message = e.getMostSpecificCause().getMessage();
        if (message != null && message.contains(OPTION_UNIQUE_CONSTRAINT)) {
            return new BusinessException(ErrorCode.DUPLICATE_PRODUCT_SIZE);
        }
        return e;
    }

    // 경로의 상점 → 상품 → 상세정보가 모두 이어져 있는지 확인 (다른 상품의 상세정보 id로 접근 차단)
    private ProductDetail getOwnedDetail(String loginId, Long storeId, Long productId, Long detailId) {
        productAccess.requireOwnedProduct(loginId, storeId, productId);
        return productDetailRepository.findById(detailId)
                .filter(d -> d.getProduct().getId().equals(productId))
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_DETAIL_NOT_FOUND));
    }
}
