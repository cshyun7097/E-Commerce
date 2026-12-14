package study.seunghyun.ecommerce.domain.product.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.repository.ProductDetailRepository;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureMockMvc
@Import(ProductDetailPersistenceTest.DatabaseConfig.class)
class ProductDetailPersistenceTest {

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
    @Autowired ProductRepository productRepository;
    @Autowired ProductDetailRepository productDetailRepository;

    @Test
    void 같은_상품에_대소문자_공백만_다른_사이즈는_중복으로_409() throws Exception {
        Product product = productFor("dup-seller");

        create(product, "dup-seller", "M").andExpect(status().isOk());
        create(product, "dup-seller", " m ").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_PRODUCT_SIZE"));

        assertThat(productDetailRepository.findByProductIdOrderByIdAsc(product.getId()))
                .extracting(ProductDetail::getSize).containsExactly("M");
    }

    @Test
    void 기존_사이즈로_수정하면_409이고_상세정보는_유지된다() throws Exception {
        String loginId = "update-dup-seller";
        Product product = productFor(loginId);
        create(product, loginId, "M").andExpect(status().isOk());
        ProductDetail detail = productDetailRepository.save(ProductDetail.builder()
                .size("L").stock(5).price(1000).product(product).build());

        update(product, loginId, detail, " m ").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_PRODUCT_SIZE"));

        ProductDetail persisted = productDetailRepository.findById(detail.getId()).orElseThrow();
        assertThat(persisted.getSize()).isEqualTo("L");
        assertThat(persisted.getStock()).isEqualTo(5);
        assertThat(persisted.getPrice()).isEqualTo(1000);
        assertThat(persisted.getVersion()).isEqualTo(detail.getVersion());
    }

    @Test
    void 차감_전에_읽은_버전으로_수정하면_409이고_재고는_유지된다() throws Exception {
        String loginId = "stock-version-seller";
        Product product = productFor(loginId);
        ProductDetail detail = productDetailRepository.save(ProductDetail.builder()
                .size("M").stock(5).price(1000).product(product).build());

        assertThat(productDetailRepository.decreaseStock(detail.getId(), 3)).isEqualTo(1);
        update(product, loginId, detail, "L").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_DETAIL_VERSION_CONFLICT"));

        ProductDetail current = productDetailRepository.findById(detail.getId()).orElseThrow();
        assertThat(current.getStock()).isEqualTo(2);
        assertThat(current.getVersion()).isEqualTo(detail.getVersion() + 1);
        update(product, loginId, current, "L").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value((int) current.getVersion() + 1));
    }

    @Test
    // 상품 삭제는 판매중지(주문 기록 보존)라 상세정보 행은 남지만, 판매자·구매자 모두 조회할 수 없음
    void 상세정보가_있는_상품을_삭제하면_상세정보도_조회되지_않는다() throws Exception {
        Product product = productFor("cascade-seller");
        create(product, "cascade-seller", "M").andExpect(status().isOk());
        Long storeId = product.getStore().getId();

        mvc.perform(delete("/api/stores/{storeId}/products/{productId}", storeId, product.getId())
                        .with(seller("cascade-seller")))
                .andExpect(status().isOk());

        mvc.perform(get("/api/stores/{storeId}/products/{productId}/details", storeId, product.getId())
                        .with(seller("cascade-seller")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
        mvc.perform(get("/api/products/{productId}/details", product.getId())
                        .with(jwt().jwt(token -> token.subject("buyer")).authorities(new SimpleGrantedAuthority("ROLE_BUYER"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void 재고는_남은_수량_안에서_양수만_차감된다() {
        ProductDetail detail = productDetailRepository.save(ProductDetail.builder().size("M").stock(5).price(1000)
                .product(productFor("stock-seller")).build());

        assertThat(productDetailRepository.decreaseStock(detail.getId(), 3)).isEqualTo(1);
        assertThat(productDetailRepository.decreaseStock(detail.getId(), 3)).isZero();
        assertThat(productDetailRepository.decreaseStock(detail.getId(), 0)).isZero();
        assertThat(productDetailRepository.decreaseStock(detail.getId(), -3)).isZero();
        ProductDetail persisted = productDetailRepository.findById(detail.getId()).orElseThrow();
        assertThat(persisted.getStock()).isEqualTo(2);
        assertThat(persisted.getVersion()).isEqualTo(detail.getVersion() + 1);
    }

    @Test
    void 구매자는_활성_상점_상품의_상세정보만_조회한다() throws Exception {
        Product product = productFor("public-seller");
        create(product, "public-seller", "M").andExpect(status().isOk());
        var buyer = jwt().jwt(token -> token.subject("buyer")).authorities(new SimpleGrantedAuthority("ROLE_BUYER"));

        mvc.perform(get("/api/products/{productId}/details", product.getId()).with(buyer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].size").value("M"));

        Store store = product.getStore();
        store.deactivate();
        storeRepository.save(store);
        mvc.perform(get("/api/products/{productId}/details", product.getId()).with(buyer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    private Product productFor(String loginId) {
        Member seller = memberRepository.save(Member.builder().name("판매자").phoneNumber("01012345678")
                .address("서울").loginId(loginId).password("x").role(Role.SELLER).build());
        Store store = storeRepository.save(Store.builder().name("상점").member(seller).build());
        return productRepository.save(Product.builder().name("셔츠").code("SH-001").store(store).build());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor seller(String loginId) {
        return jwt().jwt(token -> token.subject(loginId)).authorities(new SimpleGrantedAuthority("ROLE_SELLER"));
    }

    private ResultActions update(Product product, String loginId, ProductDetail detail, String size) throws Exception {
        return mvc.perform(put("/api/stores/{storeId}/products/{productId}/details/{detailId}",
                        product.getStore().getId(), product.getId(), detail.getId())
                .with(seller(loginId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"size":"%s","stock":10,"price":20000,"version":%d}
                        """.formatted(size, detail.getVersion())));
    }

    private ResultActions create(Product product, String loginId, String size) throws Exception {
        return mvc.perform(post("/api/stores/{storeId}/products/{productId}/details", product.getStore().getId(), product.getId())
                .with(seller(loginId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"size\":\"%s\",\"stock\":10,\"price\":20000}".formatted(size)));
    }
}
