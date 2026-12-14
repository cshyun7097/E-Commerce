package study.seunghyun.ecommerce.domain.product.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import study.seunghyun.ecommerce.domain.store.domain.Store;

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

    @Column(length = 50)
    private String category;

    // 목록 표시용 대표가. 실제 주문 가격과 재고는 사이즈별(ProductDetail)
    @Column(nullable = false)
    private long price;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    // 삭제하면 STOPPED (주문 기록이 참조할 수 있도록 행은 남김)
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'ON_SALE'")
    @Column(nullable = false)
    private ProductStatus status;

    @Builder
    public Product(String name, String code, String description, long price, Store store, String category) {
        changeCategory(category);
        this.name = name;
        this.code = code;
        this.description = description;
        this.price = price;
        this.store = store;
        this.status = ProductStatus.ON_SALE;
    }

    public void update(String name, String code, String description, long price) {
        this.name = name;
        this.code = code;
        this.description = description;
        this.price = price;
    }

    public void changeCategory(String category) {
        this.category = category == null || category.isBlank() ? null : category.strip();
    }

    public boolean isOnSale() {
        return status == ProductStatus.ON_SALE;
    }

    public void stopSale() {
        this.status = ProductStatus.STOPPED;
    }
}
