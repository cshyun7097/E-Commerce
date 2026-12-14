package study.seunghyun.ecommerce.domain.product.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

// 상품코드는 상점 안에서 유일. (store_id, code) 유니크 인덱스가 store_id FK 인덱스 역할도 함
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_product_store_id_code", columnNames = {"store_id", "code"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @ColumnDefault("0")
    @Column(nullable = false)
    private long version;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String code;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private long price;

    // 재고 변경도 version을 올리므로 동시 주문은 낙관적 락으로 한 건만 성공
    @Column(nullable = false)
    private int stock;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    // 삭제하면 STOPPED (주문 기록이 참조할 수 있도록 행은 남김)
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'ON_SALE'")
    @Column(nullable = false)
    private ProductStatus status;

    @Builder
    public Product(String name, String code, String description, long price, int stock, Store store) {
        this.name = name;
        this.code = code;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.store = store;
        this.status = ProductStatus.ON_SALE;
    }

    public void update(String name, String code, String description, long price, int stock) {
        this.name = name;
        this.code = code;
        this.description = description;
        this.price = price;
        this.stock = stock;
    }

    public boolean isOnSale() {
        return status == ProductStatus.ON_SALE;
    }

    public void stopSale() {
        this.status = ProductStatus.STOPPED;
    }

    public void decreaseStock(int quantity) {
        if (stock < quantity) {
            throw new BusinessException(ErrorCode.OUT_OF_STOCK);
        }
        stock -= quantity;
    }

    public void increaseStock(int quantity) {
        stock += quantity;
    }
}
