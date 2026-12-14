package study.seunghyun.ecommerce.domain.delivery.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.time.Instant;

// 주문 생성 시 배송전으로 함께 저장되고, 주문 취소 시 함께 삭제됨 (Order의 cascade + orphanRemoval)
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliveryStatus status;

    @Column(length = 50)
    private String carrier;

    @Column(length = 50)
    private String trackingNumber;

    // 판매자의 상태 변경과 구매자의 취소가 동시에 일어나면 한쪽만 성공
    @Version
    private Long version;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Delivery(Order order) {
        this.order = order;
        this.status = DeliveryStatus.READY;
    }

    public boolean isReady() {
        return status == DeliveryStatus.READY;
    }

    public void setTracking(String carrier, String trackingNumber) {
        this.carrier = carrier.strip();
        this.trackingNumber = trackingNumber.strip();
    }

    // 판매자는 배송전 → 배송중 → 배송완료 순서로만 변경
    public void changeStatus(DeliveryStatus next) {
        if (status.next() != next) {
            throw new BusinessException(ErrorCode.INVALID_DELIVERY_STATUS);
        }
        status = next;
    }
}
