package study.seunghyun.ecommerce.domain.review.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import study.seunghyun.ecommerce.domain.review.domain.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByOrderId(Long orderId);
}
