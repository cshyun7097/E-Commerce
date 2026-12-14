package study.seunghyun.ecommerce.domain.product.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductStatus;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByStoreIdAndStatus(Long storeId, ProductStatus status, Pageable pageable);

    @Query("""
            select p from Product p
            where p.status = study.seunghyun.ecommerce.domain.product.domain.ProductStatus.ON_SALE
              and p.store.status = study.seunghyun.ecommerce.domain.store.domain.StoreStatus.ACTIVE
              and p.store.id = coalesce(:storeId, p.store.id)
              and (:keyword = '' or locate(lower(:keyword), lower(p.name)) > 0
                   or locate(lower(:keyword), lower(coalesce(p.description, ''))) > 0)
              and (:category = '' or lower(p.category) = lower(:category))
              and (:byOption = false or exists (
                  select d.id from ProductDetail d where d.product = p and d.stock > 0
                    and (:color = '' or d.color = :color)
                    and (:size = '' or d.size = :size)
                    and d.price between :minPrice and :maxPrice))
            """)
    Page<Product> search(Long storeId, String keyword, String category, String color, String size,
                         boolean byOption, long minPrice, long maxPrice, Pageable pageable);

    boolean existsByStoreIdAndCode(Long storeId, String code);
}
