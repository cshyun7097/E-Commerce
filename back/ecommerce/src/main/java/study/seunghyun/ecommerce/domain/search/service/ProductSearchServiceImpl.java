package study.seunghyun.ecommerce.domain.search.service;

import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHitSupport;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;
import study.seunghyun.ecommerce.domain.search.document.ProductDocument;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;
import study.seunghyun.ecommerce.global.PageResponse;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductSearchServiceImpl implements ProductSearchService {

    // 상품명이 상점명보다 우선
    private static final List<String> FIELDS = List.of("name^3", "name.ngram", "storeName^2", "storeName.ngram");
    private static final int MAX_KEYWORD_LENGTH = 100;
    // Elasticsearch 기본 index.max_result_window. 넘으면 ES가 오류를 내므로 미리 막음
    private static final int MAX_RESULT_WINDOW = 10_000;

    private final ElasticsearchOperations operations;

    // 상품명 또는 상점명으로 검색, 관련도순 (클라이언트 sort 무시)
    @Override
    public PageResponse<ProductDocument> search(String keyword, Pageable pageable) {
        if (keyword == null || keyword.isBlank() || keyword.length() > MAX_KEYWORD_LENGTH
                || (long) (pageable.getPageNumber() + 1) * pageable.getPageSize() > MAX_RESULT_WINDOW) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        Pageable page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.multiMatch(m -> m.query(keyword.strip()).fields(FIELDS).operator(Operator.And)))
                .withPageable(page)
                .build();
        SearchHits<ProductDocument> hits = operations.search(query, ProductDocument.class);
        return PageResponse.from(SearchHitSupport.searchPageFor(hits, page).map(SearchHit::getContent));
    }
}
