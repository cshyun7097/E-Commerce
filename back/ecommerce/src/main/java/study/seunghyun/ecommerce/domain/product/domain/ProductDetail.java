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

// 같은 상품에서 색상과 사이즈의 조합은 유일하다.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_product_detail_product_id_size", columnNames = {"product_id", "color", "size"}))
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

    @Column(nullable = false, length = 40)
    @ColumnDefault("''")
    private String color;

    @Embedded
    private GarmentMeasurements measurements;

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
    public ProductDetail(String size, int stock, long price, Product product, String color, GarmentMeasurements measurements) {
        this.color = normalizeColor(color);
        this.measurements = measurements;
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

    public void updateOption(String color, GarmentMeasurements measurements) {
        this.color = normalizeColor(color);
        this.measurements = measurements;
    }

    public static String normalizeColor(String color) {
        return color == null ? "" : color.strip().toUpperCase(Locale.ROOT);
    }

    // " m " 과 "M" 이 다른 사이즈로 중복 등록되지 않도록
    private static String normalize(String size) {
        return size.strip().toUpperCase(Locale.ROOT);
    }
}
