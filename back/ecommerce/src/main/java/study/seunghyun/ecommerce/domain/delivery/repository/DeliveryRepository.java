package study.seunghyun.ecommerce.domain.delivery.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import study.seunghyun.ecommerce.domain.delivery.domain.Delivery;

import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    Optional<Delivery> findByOrderId(Long orderId);
}
