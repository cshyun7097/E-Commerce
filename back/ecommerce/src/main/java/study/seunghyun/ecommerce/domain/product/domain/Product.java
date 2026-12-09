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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Builder
    public Product(String name, String code, String description, Store store) {
        this.name = name;
        this.code = code;
        this.description = description;
        this.store = store;
    }

    public void update(String name, String code, String description) {
        this.name = name;
        this.code = code;
        this.description = description;
    }
}
