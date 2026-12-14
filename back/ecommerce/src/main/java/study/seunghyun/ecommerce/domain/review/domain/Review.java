package study.seunghyun.ecommerce.domain.review.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.order.domain.Order;

import java.time.Instant;

// 주문당 리뷰 1개 (order_id unique). member_id: PostgreSQL은 FK에 인덱스를 자동 생성하지 않음
@Entity
@Table(indexes = @Index(name = "idx_review_member_id", columnList = "member_id"))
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

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Builder
    public Review(String content, Member member, Order order) {
        this.content = content;
        this.member = member;
        this.order = order;
    }

    public boolean isWrittenBy(String loginId) {
        return member.getLoginId().equals(loginId);
    }

    public void changeContent(String content) {
        this.content = content;
    }
}
