package study.seunghyun.ecommerce.domain.review.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import study.seunghyun.ecommerce.domain.review.domain.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByMemberIdAndProductId(Long memberId, Long productId);

    // 목록 응답에 작성자 이름·상품명을 담으므로 함께 조회 (리뷰마다 추가 쿼리가 나가지 않도록)
    @Override
    @EntityGraph(attributePaths = {"member", "product"})
    Page<Review> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"member", "product"})
    Page<Review> findByProductId(Long productId, Pageable pageable);

    @EntityGraph(attributePaths = {"member", "product"})
    Page<Review> findByProductStoreId(Long storeId, Pageable pageable);
}
