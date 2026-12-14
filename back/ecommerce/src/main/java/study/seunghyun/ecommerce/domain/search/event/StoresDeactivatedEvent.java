package study.seunghyun.ecommerce.domain.search.event;

import java.util.List;

// 상점 삭제·판매자 탈퇴 후 발행. 커밋 후 해당 상점 상품을 색인에서 제거
public record StoresDeactivatedEvent(List<Long> storeIds) {
}
