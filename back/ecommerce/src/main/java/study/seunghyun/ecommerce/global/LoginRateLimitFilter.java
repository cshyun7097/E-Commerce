package study.seunghyun.ecommerce.global;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// 계정 잠금(5회)은 아이디를 바꿔가며 시도하는 공격을 못 막으므로 IP별로 로그인 시도 횟수를 제한
// shortcut: 서버 메모리에 저장해 서버 1대 기준으로만 정확함, 여러 대로 늘리면 Redis 등 공유 저장소로 교체
// 프록시(nginx 등) 뒤에 두면 server.forward-headers-strategy 설정이 있어야 getRemoteAddr()가 실제 클라이언트 IP
@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {

    static final int LIMIT_PER_MINUTE = 20;
    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final ObjectMapper objectMapper;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public LoginRateLimitFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    private record Window(Instant start, int count) {

        boolean isExpired(Instant now) {
            return !start.plus(WINDOW).isAfter(now);
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equals(request.getMethod()) && "/api/members/login".equals(request.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Instant now = Instant.now();
        Window window = windows.compute(request.getRemoteAddr(), (ip, old) ->
                old == null || old.isExpired(now) ? new Window(now, 1) : new Window(old.start(), old.count() + 1));
        // 많은 IP에서 요청이 와도 메모리가 계속 늘지 않도록 만료된 항목 정리
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> w.isExpired(now));
        }
        if (window.count() > LIMIT_PER_MINUTE) {
            SecurityConfig.writeError(response, objectMapper, ErrorCode.TOO_MANY_REQUESTS);
            return;
        }
        chain.doFilter(request, response);
    }
}
