package study.seunghyun.ecommerce.domain.search.service;

import org.junit.jupiter.api.Test;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.test.util.ReflectionTestUtils;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.search.document.ProductDocument;
import study.seunghyun.ecommerce.domain.search.event.ProductChangedEvent;
import study.seunghyun.ecommerce.domain.store.domain.Store;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProductIndexerTest {

    ElasticsearchOperations operations = mock(ElasticsearchOperations.class);
    ProductRepository productRepository = mock(ProductRepository.class);
    ProductIndexer indexer = new ProductIndexer(operations, productRepository);

    Member seller = Member.builder().name("판매자").phoneNumber("01012345678").address("서울")
            .loginId("seller1").password("x").role(Role.SELLER).build();
    Store store = Store.builder().name("옷가게").member(seller).build();
    Product product = Product.builder().name("셔츠").code("SH-001").price(10000L).store(store).build();

    {
        ReflectionTestUtils.setField(store, "id", 1L);
        ReflectionTestUtils.setField(product, "id", 10L);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
    }

    @Test
    void 판매중_상품은_색인한다() {
        indexer.on(new ProductChangedEvent(10L));

        verify(operations).save(new ProductDocument(10L, "셔츠", 1L, "옷가게", 10000L));
    }

    @Test
    void 판매중지_상품은_색인에서_지운다() {
        product.stopSale();

        indexer.on(new ProductChangedEvent(10L));

        verify(operations).delete("10", ProductDocument.class);
        verify(operations, never()).save(any(ProductDocument.class));
    }

    @Test
    void 비활성_상점_상품은_색인에서_지운다() {
        store.deactivate();

        indexer.on(new ProductChangedEvent(10L));

        verify(operations).delete("10", ProductDocument.class);
    }

    @Test
    void 색인_실패는_예외를_던지지_않는다() {
        when(operations.save(any(ProductDocument.class))).thenThrow(new RuntimeException("ES down"));

        indexer.on(new ProductChangedEvent(10L));
    }
}
