package study.seunghyun.ecommerce.domain.review.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.product.domain.Product;

import java.time.Instant;

// 회원당 상품별 리뷰 1개 (member_id, product_id unique). order: 리뷰 근거가 된 배송완료 주문
// product_id: PostgreSQL은 FK에 인덱스를 자동 생성하지 않음 (상품별 리뷰 목록 조회에 사용)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_review_member_product", columnNames = {"member_id", "product_id"}),
        indexes = @Index(name = "idx_review_product_id", columnList = "product_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String content;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Builder
    public Review(String content, Member member, Order order, Product product) {
        this.content = content;
        this.member = member;
        this.order = order;
        this.product = product;
    }

    public boolean isWrittenBy(String loginId) {
        return member.getLoginId().equals(loginId);
    }

    public void changeContent(String content) {
        this.content = content;
    }
}
