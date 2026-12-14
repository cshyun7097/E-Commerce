package study.seunghyun.ecommerce.domain.order.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import study.seunghyun.ecommerce.domain.order.domain.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByMemberLoginId(String loginId, Pageable pageable);

    Page<Order> findByStoreId(Long storeId, Pageable pageable);
}
