package study.seunghyun.ecommerce.domain.product.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.Locale;

// 사이즈는 상품 안에서 유일. (product_id, size) 유니크 인덱스가 product_id FK 인덱스 역할도 함
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_product_detail_product_id_size", columnNames = {"product_id", "size"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @ColumnDefault("0")
    @Column(nullable = false)
    private long version;

    @Column(nullable = false)
    private String size;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private long price;

    // 상품 삭제 시 DB가 상세정보도 함께 삭제
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Product product;

    @Builder
    public ProductDetail(String size, int stock, long price, Product product) {
        this.size = normalize(size);
        this.stock = stock;
        this.price = price;
        this.product = product;
    }

    public void update(String size, int stock, long price) {
        this.size = normalize(size);
        this.stock = stock;
        this.price = price;
    }

    // " m " 과 "M" 이 다른 사이즈로 중복 등록되지 않도록
    private static String normalize(String size) {
        return size.strip().toUpperCase(Locale.ROOT);
    }
}
