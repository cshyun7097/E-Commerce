package study.seunghyun.ecommerce.domain.order.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import study.seunghyun.ecommerce.domain.delivery.domain.Delivery;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// order는 SQL 예약어라 테이블명은 orders. 한 주문은 한 상점의 상품만 담음 (판매자가 주문 단위로 배송 처리)
// member_id, store_id: PostgreSQL은 FK에 인덱스를 자동 생성하지 않음 (구매자/상점별 주문 목록 조회에 사용)
@Entity
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_member_id", columnList = "member_id"),
        @Index(name = "idx_orders_store_id", columnList = "store_id")})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String receiverName;

    @Column(nullable = false)
    private String receiverPhone;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    // 배송 현황. 주문과 함께 생성되고 취소 시 삭제됨 (취소된 주문은 null)
    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private Delivery delivery;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Builder
    public Order(String address, String receiverName, String receiverPhone, Member member, Store store) {
        this.address = address;
        this.receiverName = receiverName;
        this.receiverPhone = receiverPhone.replace("-", "");
        this.member = member;
        this.store = store;
        this.status = OrderStatus.ORDERED;
        this.delivery = new Delivery(this);
    }

    // 상품의 현재 가격으로 담고 재고를 차감
    public void addItem(Product product, int quantity) {
        product.decreaseStock(quantity);
        items.add(new OrderItem(this, product, quantity));
    }

    public long getTotalPrice() {
        return items.stream().mapToLong(OrderItem::getTotalPrice).sum();
    }

    public boolean isOrderedBy(String loginId) {
        return member.getLoginId().equals(loginId);
    }

    // 배송이 시작되면 배송지를 바꿀 수 없음
    public void changeShippingInfo(String address, String receiverName, String receiverPhone) {
        requireBeforeShipping();
        this.address = address;
        this.receiverName = receiverName;
        this.receiverPhone = receiverPhone.replace("-", "");
    }

    // 취소는 배송 전에만 가능하고 재고를 되돌림. 주문 기록은 남기고 배송 현황은 삭제
    public void cancel() {
        requireBeforeShipping();
        status = OrderStatus.CANCELED;
        delivery = null;
        items.forEach(item -> item.getProduct().increaseStock(item.getQuantity()));
    }

    private void requireBeforeShipping() {
        if (status != OrderStatus.ORDERED || !delivery.isReady()) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATUS);
        }
    }
}
