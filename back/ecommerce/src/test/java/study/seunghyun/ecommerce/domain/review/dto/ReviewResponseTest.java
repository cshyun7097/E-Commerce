package study.seunghyun.ecommerce.domain.review.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewResponseTest {

    @Test
    void 작성자_이름은_첫_글자와_마지막_글자만_노출한다() {
        assertThat(ReviewResponse.mask("홍")).isEqualTo("*");
        assertThat(ReviewResponse.mask("홍길")).isEqualTo("홍*");
        assertThat(ReviewResponse.mask("홍길동")).isEqualTo("홍*동");
        assertThat(ReviewResponse.mask("남궁길동")).isEqualTo("남**동");
    }
}
