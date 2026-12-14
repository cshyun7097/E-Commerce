package study.seunghyun.ecommerce.domain.claim;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

interface ClaimRepository extends JpaRepository<OrderClaim, Long> {

    List<OrderClaim> findByItemOrderIdOrderByIdDesc(Long orderId);

    Optional<OrderClaim> findByIdAndItemOrderId(Long id, Long orderId);

    @Query("select coalesce(sum(c.quantity), 0) from OrderClaim c where c.item.id = :itemId and c.status not in :excluded")
    long claimedQuantity(Long itemId, Collection<OrderClaim.Status> excluded);
}
