package study.seunghyun.ecommerce.domain.cart;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface CartRepository extends JpaRepository<CartItem, Long> {

    @EntityGraph(attributePaths = {"detail", "detail.product", "detail.product.store"})
    List<CartItem> findByMemberIdOrderByIdAsc(Long memberId);

    Optional<CartItem> findByMemberIdAndDetailId(Long memberId, Long detailId);

    List<CartItem> findByMemberIdAndDetailProductStoreIdOrderByDetailIdAsc(Long memberId, Long storeId);
}
