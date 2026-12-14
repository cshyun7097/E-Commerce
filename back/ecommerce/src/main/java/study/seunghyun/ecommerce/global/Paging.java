package study.seunghyun.ecommerce.global;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class Paging {

    private Paging() {
    }

    // 목록은 클라이언트 sort 값을 무시하고 최신순 고정 (잘못된 속성은 500, member.password 같은 정렬도 막음)
    public static Pageable latestFirst(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "id"));
    }
}
