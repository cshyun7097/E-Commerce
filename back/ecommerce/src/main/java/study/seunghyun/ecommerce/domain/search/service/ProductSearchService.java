package study.seunghyun.ecommerce.domain.search.service;

import org.springframework.data.domain.Pageable;
import study.seunghyun.ecommerce.domain.search.document.ProductDocument;
import study.seunghyun.ecommerce.global.PageResponse;

public interface ProductSearchService {

    PageResponse<ProductDocument> search(String keyword, Pageable pageable);
}
