package study.seunghyun.ecommerce.domain.claim;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import study.seunghyun.ecommerce.domain.order.domain.OrderItem;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.time.Instant;

@Entity
@Table(indexes = @Index(columnList = "item_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderClaim {

    public enum Type { RETURN, EXCHANGE }
    public enum Status { REQUESTED, APPROVED, REJECTED, CANCELED, REFUND_PENDING, RECEIVED, SHIPPED, COMPLETED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private OrderItem item;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, length = 500)
    private String reason;

    private Long replacementDetailId;

    @Column(length = 500)
    private String returnInstructions;

    @Column(length = 50)
    private String carrier;

    @Column(length = 50)
    private String trackingNumber;

    @CreationTimestamp
    private Instant createdAt;

    OrderClaim(OrderItem item, Type type, int quantity, String reason, Long replacementDetailId) {
        this.item = item;
        this.type = type;
        this.quantity = quantity;
        this.reason = reason;
        this.replacementDetailId = replacementDetailId;
        this.status = Status.REQUESTED;
    }

    void transition(Status from, Status to) {
        if (status != from) {
            throw new BusinessException(ErrorCode.INVALID_CLAIM);
        }
        status = to;
    }

    void approve(String instructions) {
        transition(Status.REQUESTED, Status.APPROVED);
        returnInstructions = instructions.strip();
    }

    void convertToReturn() {
        transition(Status.RECEIVED, Status.REFUND_PENDING);
        type = Type.RETURN;
        replacementDetailId = null;
    }

    void ship(String carrier, String trackingNumber) {
        transition(Status.RECEIVED, Status.SHIPPED);
        this.carrier = carrier.strip();
        this.trackingNumber = trackingNumber.strip();
    }

    long refundAmount() {
        return type == Type.RETURN ? item.getPrice() * quantity : 0;
    }
}
