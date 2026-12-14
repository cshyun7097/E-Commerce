package study.seunghyun.ecommerce.domain.order.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;

// 상품명·사이즈·가격은 주문 시점 값을 복사해 둠 (상품이 수정·삭제돼도 주문 내역은 그대로)
// product_detail_id: 판매자가 사이즈를 삭제하면 DB가 null로 바꿈 (이후 취소해도 그 사이즈 재고는 복구하지 않음)
@Entity
@Table(indexes = {
        @Index(name = "idx_order_item_order_id", columnList = "order_id"),
        @Index(name = "idx_order_item_product_detail_id", columnList = "product_detail_id")})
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_detail_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private ProductDetail detail;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private String size;

    private String color;

    // 단가 (사이즈별 가격)
    @Column(nullable = false)
    private long price;

    @Column(nullable = false)
    private int quantity;

    OrderItem(Order order, ProductDetail detail, int quantity) {
        this.order = order;
        this.product = detail.getProduct();
        this.detail = detail;
        this.productName = product.getName();
        this.size = detail.getSize();
        this.color = detail.getColor();
        this.price = detail.getPrice();
        this.quantity = quantity;
    }

    public long getTotalPrice() {
        return price * quantity;
    }
}
