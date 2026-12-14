package study.seunghyun.ecommerce.domain.search.service;

import co.elastic.clients.elasticsearch._types.FieldValue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.query.DeleteQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.search.document.ProductDocument;
import study.seunghyun.ecommerce.domain.search.event.ProductChangedEvent;
import study.seunghyun.ecommerce.domain.search.event.StoresDeactivatedEvent;

import java.util.List;

// DB가 원본, Elasticsearch는 검색용 사본. 색인 실패는 로그만 남기고 주문·상품 처리를 막지 않음 (다음 기동 시 전체 재색인으로 복구)
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductIndexer {

    private final ElasticsearchOperations operations;
    private final ProductRepository productRepository;

    // ddl-auto: create-drop이라 기동 때마다 DB가 새로 만들어지므로 색인도 새로 만듦
    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void reindexAll() {
        try {
            IndexOperations index = operations.indexOps(ProductDocument.class);
            index.delete();
            index.createWithMapping();
            // shortcut: 전체 상품을 한 번에 메모리로 올림, 상품이 많아지면 페이지 단위로 나눠 색인
            List<ProductDocument> documents = productRepository.findAllSearchable().stream()
                    .map(ProductDocument::from).toList();
            if (!documents.isEmpty()) {
                operations.save(documents);
            }
            log.info("상품 검색 색인 완료: {}건", documents.size());
        } catch (RuntimeException e) {
            log.warn("상품 검색 색인 실패 (Elasticsearch 확인 필요)", e);
        }
    }

    // 커밋 후 실행되므로 상점·상품을 다시 읽으려면 새 트랜잭션 필요
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void on(ProductChangedEvent event) {
        try {
            productRepository.findById(event.productId())
                    .filter(product -> product.isOnSale() && product.getStore().isActive())
                    .ifPresentOrElse(product -> operations.save(ProductDocument.from(product)),
                            () -> operations.delete(String.valueOf(event.productId()), ProductDocument.class));
        } catch (RuntimeException e) {
            log.warn("상품 색인 실패 productId={}", event.productId(), e);
        }
    }

    @TransactionalEventListener
    public void on(StoresDeactivatedEvent event) {
        if (event.storeIds().isEmpty()) {
            return;
        }
        try {
            List<FieldValue> storeIds = event.storeIds().stream().map(FieldValue::of).toList();
            NativeQuery query = NativeQuery.builder()
                    .withQuery(q -> q.terms(t -> t.field("storeId").terms(v -> v.value(storeIds))))
                    .build();
            operations.delete(DeleteQuery.builder(query).build(), ProductDocument.class);
        } catch (RuntimeException e) {
            log.warn("상점 상품 색인 제거 실패 storeIds={}", event.storeIds(), e);
        }
    }
}
