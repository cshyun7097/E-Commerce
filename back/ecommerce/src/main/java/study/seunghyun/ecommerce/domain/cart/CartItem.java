package study.seunghyun.ecommerce.domain.cart;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "detail_id"}),
        indexes = @Index(columnList = "detail_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ProductDetail detail;

    @Column(nullable = false)
    private int quantity;

    public CartItem(Member member, ProductDetail detail) {
        this.member = member;
        this.detail = detail;
    }

    public void changeQuantity(int quantity) {
        this.quantity = quantity;
    }
}
