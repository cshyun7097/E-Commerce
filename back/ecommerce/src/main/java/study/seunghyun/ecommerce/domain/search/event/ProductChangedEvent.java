package study.seunghyun.ecommerce.domain.search.event;

// 상품 등록·수정·판매중지 후 발행. 커밋 후 ProductIndexer가 DB 상태대로 색인을 맞춤
public record ProductChangedEvent(Long productId) {
}
