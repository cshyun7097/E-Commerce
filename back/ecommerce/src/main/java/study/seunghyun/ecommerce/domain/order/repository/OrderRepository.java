package study.seunghyun.ecommerce.domain.order.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import study.seunghyun.ecommerce.domain.order.domain.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> lockById(Long id);

    // delivery는 mappedBy 쪽 OneToOne이라 지연 로딩되지 않음. 함께 조회해 주문마다 추가 쿼리가 나가지 않도록
    @EntityGraph(attributePaths = "delivery")
    Page<Order> findByMemberLoginId(String loginId, Pageable pageable);

    @EntityGraph(attributePaths = "delivery")
    Page<Order> findByStoreId(Long storeId, Pageable pageable);

    // 배송완료 전 주문. 취소된 주문은 배송 정보가 없어 join에서 빠짐
    @Query("""
            select count(o) > 0 from Order o join o.delivery d
            where o.store.id = :storeId
            and d.status <> study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus.DELIVERED
            """)
    boolean existsPendingByStoreId(Long storeId);

    @Query("""
            select count(o) > 0 from Order o left join o.delivery d
            where o.store.member.id = :memberId and (
                d.status <> study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus.DELIVERED
                or o.paymentStatus = study.seunghyun.ecommerce.domain.order.domain.PaymentStatus.REFUND_PENDING
                or exists (select c.id from OrderClaim c where c.item.order = o
                           and c.status in (REQUESTED, APPROVED, REFUND_PENDING, RECEIVED))
            )
            """)
    boolean existsPendingByStoreMemberId(Long memberId);
}
