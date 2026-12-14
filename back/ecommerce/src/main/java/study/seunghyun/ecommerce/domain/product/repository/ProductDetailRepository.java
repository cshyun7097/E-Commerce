package study.seunghyun.ecommerce.domain.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;

import java.util.List;

public interface ProductDetailRepository extends JpaRepository<ProductDetail, Long> {

    List<ProductDetail> findByProductIdOrderByIdAsc(Long productId);

    // 주문용 재고 차감. 조회 후 수정하면 동시 주문 시 초과 판매가 나므로 DB에서 조건부로 한 번에 차감. 0이면 재고 부족
    // 버전도 증가시켜 차감 전 재고를 읽은 수정 요청이 덮어쓰지 못하게 함
    // 벌크 쿼리라 영속성 컨텍스트에 이미 올라온 ProductDetail은 갱신되지 않음
    @Transactional
    @Modifying
    @Query("""
            update ProductDetail d set d.stock = d.stock - :quantity, d.version = d.version + 1
            where d.id = :id and :quantity > 0 and d.stock >= :quantity
            """)
    int decreaseStock(Long id, int quantity);

    // 주문 취소 시 재고 복구. 차감과 같은 이유로 DB에서 한 번에 더하고 버전도 증가
    @Transactional
    @Modifying
    @Query("update ProductDetail d set d.stock = d.stock + :quantity, d.version = d.version + 1 where d.id = :id")
    int increaseStock(Long id, int quantity);
}
