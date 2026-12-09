package study.seunghyun.ecommerce.domain.product.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByStoreId(Long storeId, Pageable pageable);

    boolean existsByStoreIdAndCode(Long storeId, String code);
}
