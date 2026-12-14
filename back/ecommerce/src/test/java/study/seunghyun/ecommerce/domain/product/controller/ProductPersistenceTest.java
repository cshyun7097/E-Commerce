package study.seunghyun.ecommerce.domain.product.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureMockMvc
@Import(ProductPersistenceTest.DatabaseConfig.class)
class ProductPersistenceTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfig {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:17-alpine");
        }
    }

    @Autowired MockMvc mvc;
    @Autowired MemberRepository memberRepository;
    @Autowired StoreRepository storeRepository;
    @MockitoSpyBean ProductRepository productRepository;

    @Test
    void 같은_상점의_동시_등록은_한_건만_성공한다() throws Exception {
        Long storeId = storeFor("concurrent-seller").getId();
        synchronizeDuplicateChecks(storeId, "RACE");

        assertConflict("DUPLICATE_PRODUCT_CODE", () -> create(storeId, "concurrent-seller", "RACE"),
                () -> create(storeId, "concurrent-seller", "RACE"));

        assertThat(productRepository.findAll()).filteredOn(product -> product.getStore().getId().equals(storeId))
                .extracting(Product::getCode).containsExactly("RACE");
    }

    @Test
    void 같은_상점의_두_상품을_같은_코드로_동시_수정하면_한_건만_성공한다() throws Exception {
        Store store = storeFor("update-seller");
        Product first = productRepository.save(Product.builder().name("첫 상품").code("FIRST").store(store).build());
        Product second = productRepository.save(Product.builder().name("둘째 상품").code("SECOND").store(store).build());
        synchronizeDuplicateChecks(store.getId(), "UPDATE-RACE");

        assertConflict("DUPLICATE_PRODUCT_CODE", () -> update(store.getId(), first.getId(), "update-seller", "UPDATE-RACE"),
                () -> update(store.getId(), second.getId(), "update-seller", "UPDATE-RACE"));
    }

    @Test
    void 같은_상품을_같은_버전으로_동시_수정하면_한_건만_성공한다() throws Exception {
        Store store = storeFor("locking-seller");
        Product product = productRepository.save(Product.builder().name("셔츠").code("BEFORE").store(store).build());
        synchronizeDuplicateChecks(store.getId(), "AFTER");

        assertConflict("PRODUCT_VERSION_CONFLICT",
                () -> update(store.getId(), product.getId(), "locking-seller", "AFTER"),
                () -> update(store.getId(), product.getId(), "locking-seller", "AFTER"));
        assertThat(productRepository.findById(product.getId()).orElseThrow().getVersion()).isEqualTo(1L);
    }

    @Test
    void 서로_다른_상점에서_같은_코드를_등록할_수_있다() throws Exception {
        Store first = storeFor("multi-store-seller");
        Store second = storeRepository.save(Store.builder().name("다른 상점").member(first.getMember()).build());

        create(first.getId(), "multi-store-seller", "SHARED").andExpect(status().isOk());
        create(second.getId(), "multi-store-seller", "SHARED").andExpect(status().isOk());
    }

    @Test
    void 수정_응답은_갱신된_버전을_반환하고_이전_버전은_거절한다() throws Exception {
        Store store = storeFor("version-seller");
        create(store.getId(), "version-seller", "VERSION").andExpect(status().isOk()).andExpect(jsonPath("$.data.version").value(0));
        Long productId = productRepository.findAll().stream()
                .filter(product -> product.getStore().getId().equals(store.getId()))
                .findFirst().orElseThrow().getId();

        update(store.getId(), productId, "version-seller", "VERSION").andExpect(status().isOk()).andExpect(jsonPath("$.data.version").value(1));
        update(store.getId(), productId, "version-seller", "VERSION").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_VERSION_CONFLICT"));
        mvc.perform(get("/api/stores/{storeId}/products/{productId}", store.getId(), productId)
                        .with(jwt().jwt(token -> token.subject("version-seller"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SELLER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(1));
    }

    private void synchronizeDuplicateChecks(Long storeId, String code) {
        CyclicBarrier checked = new CyclicBarrier(2);
        doAnswer(invocation -> {
            // 아직 존재하지 않는 코드에 대해 두 요청이 모두 사전 검사를 통과하도록 맞춘다.
            checked.await(10, TimeUnit.SECONDS);
            return false;
        }).when(productRepository).existsByStoreIdAndCode(storeId, code);
    }

    private void assertConflict(String errorCode, Callable<ResultActions> firstRequest,
                                Callable<ResultActions> secondRequest)
            throws Exception {
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(firstRequest);
            var second = executor.submit(secondRequest);
            var responses = List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS));
            assertThat(responses).extracting(response -> response.andReturn().getResponse().getStatus())
                    .containsExactlyInAnyOrder(200, 409);
            for (ResultActions response : responses) {
                if (response.andReturn().getResponse().getStatus() == 409) {
                    response.andExpect(jsonPath("$.code").value(errorCode));
                }
            }
        }
    }

    private Store storeFor(String loginId) {
        Member seller = memberRepository.save(Member.builder().name("판매자").phoneNumber("01012345678")
                .address("서울").loginId(loginId).password("x").role(Role.SELLER).build());
        return storeRepository.save(Store.builder().name("상점").member(seller).build());
    }

    private ResultActions create(Long storeId, String loginId, String code) throws Exception {
        return mvc.perform(post("/api/stores/{storeId}/products", storeId)
                .with(jwt().jwt(token -> token.subject(loginId)).authorities(new SimpleGrantedAuthority("ROLE_SELLER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"셔츠\",\"code\":\"%s\",\"price\":10000,\"stock\":5}".formatted(code)));
    }

    private ResultActions update(Long storeId, Long productId, String loginId, String code) throws Exception {
        return mvc.perform(put("/api/stores/{storeId}/products/{productId}", storeId, productId)
                .with(jwt().jwt(token -> token.subject(loginId)).authorities(new SimpleGrantedAuthority("ROLE_SELLER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 셔츠\",\"code\":\"%s\",\"price\":10000,\"stock\":5,\"version\":0}".formatted(code)));
    }
}
