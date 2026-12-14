package study.seunghyun.ecommerce.global;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimitFilterTest {

    LoginRateLimitFilter filter = new LoginRateLimitFilter(JsonMapper.builder().build());

    MockHttpServletResponse send(String method, String uri, String ip) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void 같은_IP의_로그인은_1분에_정해진_횟수까지만_허용한다() throws Exception {
        for (int i = 0; i < LoginRateLimitFilter.LIMIT_PER_MINUTE; i++) {
            assertThat(send("POST", "/api/members/login", "1.1.1.1").getStatus()).isEqualTo(200);
        }

        MockHttpServletResponse blocked = send("POST", "/api/members/login", "1.1.1.1");
        assertThat(blocked.getStatus()).isEqualTo(429);
        assertThat(blocked.getContentAsString()).contains("TOO_MANY_REQUESTS");
        // 다른 IP와 로그인 외 요청은 영향 없음
        assertThat(send("POST", "/api/members/login", "2.2.2.2").getStatus()).isEqualTo(200);
        assertThat(send("POST", "/api/members/signup", "1.1.1.1").getStatus()).isEqualTo(200);
    }
}
