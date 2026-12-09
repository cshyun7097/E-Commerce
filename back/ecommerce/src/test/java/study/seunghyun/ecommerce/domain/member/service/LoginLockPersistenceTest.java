package study.seunghyun.ecommerce.domain.member.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.member.dto.LoginRequest;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@Import(LoginLockPersistenceTest.DatabaseConfig.class)
class LoginLockPersistenceTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfig {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:17-alpine");
        }
    }

    @Autowired AuthService authService;
    @Autowired MemberRepository memberRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void 동시에_5번_틀려도_실패_횟수가_유실되지_않고_잠긴다() throws Exception {
        memberRepository.save(Member.builder().name("홍길동").phoneNumber("01012345678").address("서울")
                .loginId("racer1").password(passwordEncoder.encode("password1")).role(Role.BUYER).build());
        LoginRequest wrong = LoginRequest.builder().loginId("racer1").password("wrong-password").build();
        CyclicBarrier start = new CyclicBarrier(5);

        try (var executor = Executors.newFixedThreadPool(5)) {
            List<Future<?>> results = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                results.add(executor.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return authService.login(wrong);
                }));
            }
            for (Future<?> result : results) {
                assertThatThrownBy(() -> result.get(20, TimeUnit.SECONDS)).hasCauseInstanceOf(BadCredentialsException.class);
            }
        }

        assertThat(memberRepository.findByLoginId("racer1").orElseThrow().isLocked()).isTrue();
    }
}
