package study.seunghyun.ecommerce.domain.order.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import study.seunghyun.ecommerce.domain.product.domain.Product;

// 상품명·가격은 주문 시점 값을 복사해 둠 (상품이 수정·삭제돼도 주문 내역은 그대로)
@Entity
@Table(indexes = @Index(name = "idx_order_item_order_id", columnList = "order_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private String productName;

    // 단가
    @Column(nullable = false)
    private long price;

    @Column(nullable = false)
    private int quantity;

    OrderItem(Order order, Product product, int quantity) {
        this.order = order;
        this.product = product;
        this.productName = product.getName();
        this.price = product.getPrice();
        this.quantity = quantity;
    }

    public long getTotalPrice() {
        return price * quantity;
    }
}
