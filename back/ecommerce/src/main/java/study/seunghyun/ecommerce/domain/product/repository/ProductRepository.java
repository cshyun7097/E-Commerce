package study.seunghyun.ecommerce.domain.product.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductStatus;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByStoreIdAndStatus(Long storeId, ProductStatus status, Pageable pageable);

    boolean existsByStoreIdAndCode(Long storeId, String code);

    // 검색 색인 대상: 활성 상점의 판매중 상품
    @Query("select p from Product p join fetch p.store s where p.status = study.seunghyun.ecommerce.domain.product.domain.ProductStatus.ON_SALE and s.status = study.seunghyun.ecommerce.domain.store.domain.StoreStatus.ACTIVE")
    List<Product> findAllSearchable();
}
