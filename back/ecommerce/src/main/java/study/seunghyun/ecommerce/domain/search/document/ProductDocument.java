package study.seunghyun.ecommerce.domain.search.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;
import study.seunghyun.ecommerce.domain.product.domain.Product;

// 검색용 상품 색인. 판매중 상품 + 활성 상점만 들어감 (ProductIndexer가 DB와 맞춤)
// 이름은 nori 형태소(korean)로, .ngram 서브필드는 2글자 단위로 색인해 "운동" 같은 부분 검색도 잡음
@Document(indexName = "products", createIndex = false)
@Setting(settingPath = "elasticsearch/product-settings.json")
public record ProductDocument(
        @Id Long id,
        @MultiField(mainField = @Field(type = FieldType.Text, analyzer = "korean"),
                otherFields = @InnerField(suffix = "ngram", type = FieldType.Text, analyzer = "bigram"))
        String name,
        @Field(type = FieldType.Long) Long storeId,
        @MultiField(mainField = @Field(type = FieldType.Text, analyzer = "korean"),
                otherFields = @InnerField(suffix = "ngram", type = FieldType.Text, analyzer = "bigram"))
        String storeName,
        @Field(type = FieldType.Long) long price) {

    public static ProductDocument from(Product product) {
        return new ProductDocument(product.getId(), product.getName(), product.getStore().getId(),
                product.getStore().getName(), product.getPrice());
    }
}
