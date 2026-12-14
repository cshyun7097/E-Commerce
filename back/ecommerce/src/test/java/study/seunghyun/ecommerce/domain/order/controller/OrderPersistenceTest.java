package study.seunghyun.ecommerce.domain.order.controller;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import study.seunghyun.ecommerce.domain.delivery.repository.DeliveryRepository;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.repository.ProductDetailRepository;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureMockMvc
@Import(OrderPersistenceTest.DatabaseConfig.class)
class OrderPersistenceTest {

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
    @Autowired DeliveryRepository deliveryRepository;

    @Test
    void 주문_조회_취소_후_상품을_삭제해도_주문_기록은_남는다() throws Exception {
        ProductDetail detail = detailFor("history-seller", 3);
        Product product = detail.getProduct();
        buyer("history-buyer");

        Integer orderId = JsonPath.read(order("history-buyer", detail.getId(), 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPrice").value(20000))
                .andExpect(jsonPath("$.data.items[0].size").value("M"))
                .andExpect(jsonPath("$.data.address").value("서울 집"))
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.data.deliveryStatus").value("READY"))
                .andReturn().getResponse().getContentAsString(), "$.data.id");
        assertThat(stockOf(detail)).isEqualTo(1);

        mvc.perform(get("/api/orders").with(asBuyer("history-buyer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].items[0].productName").value("셔츠"));
        mvc.perform(post("/api/orders/{orderId}/cancel", orderId).with(asBuyer("history-buyer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELED"))
                .andExpect(jsonPath("$.data.deliveryStatus").isEmpty());
        assertThat(deliveryRepository.findByOrderId(orderId.longValue())).isEmpty();
        assertThat(stockOf(detail)).isEqualTo(3);

        Long storeId = product.getStore().getId();
        mvc.perform(delete("/api/stores/{storeId}/products/{productId}", storeId, product.getId())
                        .with(jwt().jwt(token -> token.subject("history-seller"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SELLER"))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/orders/{orderId}", orderId).with(asBuyer("history-buyer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].productName").value("셔츠"));
    }

    @Test
    void 판매자가_배송을_시작하면_구매자는_취소할_수_없고_판매자만_배송완료_처리한다() throws Exception {
        ProductDetail detail = detailFor("delivery-seller", 3);
        buyer("delivery-buyer");
        Integer orderId = JsonPath.read(order("delivery-buyer", detail.getId(), 1)
                .andReturn().getResponse().getContentAsString(), "$.data.id");
        Long storeId = detail.getProduct().getStore().getId();
        RequestPostProcessor seller = jwt().jwt(token -> token.subject("delivery-seller"))
                .authorities(new SimpleGrantedAuthority("ROLE_SELLER"));

        String shipping = """
                {"status":"SHIPPING","carrier":"택배사","trackingNumber":"123456789"}
                """;
        mvc.perform(patch("/api/stores/{storeId}/orders/{orderId}/delivery", storeId, orderId).with(seller)
                        .contentType(MediaType.APPLICATION_JSON).content(shipping))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/stores/{storeId}/orders/{orderId}/payment", storeId, orderId).with(seller)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"action":"CONFIRM","amount":10000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatus").value("PAID"));
        mvc.perform(patch("/api/stores/{storeId}/orders/{orderId}/delivery", storeId, orderId).with(seller)
                        .contentType(MediaType.APPLICATION_JSON).content(shipping))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPING"));
        mvc.perform(post("/api/orders/{orderId}/cancel", orderId).with(asBuyer("delivery-buyer")))
                .andExpect(status().isConflict());
        // 배송이 끝나지 않은 주문이 있으면 상점을 삭제할 수 없음
        mvc.perform(delete("/api/stores/{storeId}", storeId).with(seller))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PENDING_ORDERS_EXIST"));
        mvc.perform(patch("/api/stores/{storeId}/orders/{orderId}/delivery", storeId, orderId).with(seller)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/orders/{orderId}", orderId).with(asBuyer("delivery-buyer")))
                .andExpect(jsonPath("$.data.status").value("ORDERED"))
                .andExpect(jsonPath("$.data.deliveryStatus").value("DELIVERED"))
                .andExpect(jsonPath("$.data.delivery.trackingNumber").value("123456789"));
        mvc.perform(delete("/api/stores/{storeId}", storeId).with(seller))
                .andExpect(status().isOk());
    }

    @Test
    void 마지막_재고를_동시에_주문하면_한_건만_성공한다() throws Exception {
        ProductDetail detail = detailFor("race-seller", 1);
        buyer("race-buyer1");
        buyer("race-buyer2");

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> order("race-buyer1", detail.getId(), 1));
            var second = executor.submit(() -> order("race-buyer2", detail.getId(), 1));
            List<ResultActions> responses = List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS));
            // 조건부 UPDATE라 늦게 차감하는 쪽은 OUT_OF_STOCK
            assertThat(responses).extracting(response -> response.andReturn().getResponse().getStatus())
                    .containsExactlyInAnyOrder(200, 409);
        }
        assertThat(stockOf(detail)).isZero();
    }

    @Test
    void 판매자가_사이즈를_삭제해도_주문_기록은_남고_취소할_수_있다() throws Exception {
        ProductDetail detail = detailFor("deleted-size-seller", 3);
        buyer("deleted-size-buyer");
        Integer orderId = JsonPath.read(order("deleted-size-buyer", detail.getId(), 1)
                .andReturn().getResponse().getContentAsString(), "$.data.id");

        productDetailRepository.deleteById(detail.getId());

        mvc.perform(post("/api/orders/{orderId}/cancel", orderId).with(asBuyer("deleted-size-buyer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].size").value("M"))
                .andExpect(jsonPath("$.data.items[0].detailId").isEmpty());
    }

    @Test
    void 검색한_옵션을_장바구니에서_주문하고_상품별로_반품과_교환을_처리한다() throws Exception {
        String sellerLogin = "cart-seller";
        String buyerLogin = "cart-buyer";
        ProductDetail detail = detailFor(sellerLogin, 4);
        buyer(buyerLogin);
        RequestPostProcessor buyer = asBuyer(buyerLogin);
        RequestPostProcessor seller = jwt().jwt(token -> token.subject(sellerLogin))
                .authorities(new SimpleGrantedAuthority("ROLE_SELLER"));
        long storeId = detail.getProduct().getStore().getId();
        long productId = detail.getProduct().getId();
        Integer navyId = JsonPath.read(mvc.perform(post("/api/stores/{storeId}/products/{productId}/details",
                        storeId, productId).with(seller).contentType(MediaType.APPLICATION_JSON).content("""
                                {"size":"M","color":"navy","stock":4,"price":11000,"measurements":{"lengthCm":66.5}}
                                """))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.data.id");
        ProductDetail navy = productDetailRepository.findById(navyId.longValue()).orElseThrow();
        mvc.perform(get("/api/products/{productId}/details", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[1].measurements.lengthCm").value(66.5));

        mvc.perform(get("/api/products").param("storeId", String.valueOf(storeId)).param("category", "상의")
                        .param("color", "navy").param("optionSize", "M").param("minPrice", "11000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(detail.getProduct().getId()));
        mvc.perform(put("/api/cart/items/{detailId}", navy.getId()).with(buyer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":2}"))
                .andExpect(status().isOk());
        String checkout = mvc.perform(post("/api/cart/stores/{storeId}/checkout", storeId).with(buyer)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"address":"서울","receiverName":"구매자","receiverPhone":"01012345678"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.items[0].color").value("NAVY"))
                .andReturn().getResponse().getContentAsString();
        int orderId = JsonPath.read(checkout, "$.data.id");
        int itemId = JsonPath.read(checkout, "$.data.items[0].id");
        mvc.perform(get("/api/cart").with(buyer)).andExpect(jsonPath("$.data").isEmpty());
        assertThat(stockOf(navy)).isEqualTo(2);

        String manage = "/api/stores/{storeId}/orders/{orderId}";
        mvc.perform(patch(manage + "/payment", storeId, orderId).with(seller)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"action":"CONFIRM","amount":22000}
                                """))
                .andExpect(status().isOk());
        mvc.perform(patch(manage + "/delivery", storeId, orderId).with(seller)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"status":"SHIPPING","carrier":"택배사","trackingNumber":"12345"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(patch(manage + "/delivery", storeId, orderId).with(seller)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isOk());

        String buyerClaims = "/api/orders/{orderId}/claims";
        String claim = mvc.perform(post(buyerClaims, orderId).with(buyer).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":%d,"type":"RETURN","quantity":1,"reason":"사이즈가 맞지 않음"}
                                """.formatted(itemId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refundAmount").value(11000))
                .andReturn().getResponse().getContentAsString();
        int claimId = JsonPath.read(claim, "$.data.id");
        mvc.perform(post(buyerClaims, orderId).with(buyer).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":%d,"type":"RETURN","quantity":2,"reason":"사이즈가 맞지 않음"}
                                """.formatted(itemId)))
                .andExpect(status().isConflict());

        String claimPath = manage + "/claims/{claimId}";
        mvc.perform(patch(claimPath, storeId, orderId, claimId).with(seller).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"APPROVE","returnInstructions":"판매자 주소로 발송"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(patch(claimPath, storeId, orderId, claimId).with(seller).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"RECEIVE","restock":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REFUND_PENDING"));
        mvc.perform(patch(claimPath, storeId, orderId, claimId).with(seller).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"CONFIRM_REFUND","amount":11000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
        assertThat(stockOf(navy)).isEqualTo(3);

        var replacement = productDetailRepository.save(ProductDetail.builder().size("L").color("navy")
                .product(detail.getProduct()).stock(1).price(11000L).build());
        String exchange = mvc.perform(post(buyerClaims, orderId).with(buyer).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":%d,"type":"EXCHANGE","quantity":1,"reason":"사이즈 변경","replacementDetailId":%d}
                                """.formatted(itemId, replacement.getId())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        int exchangeId = JsonPath.read(exchange, "$.data.id");
        mvc.perform(patch(claimPath, storeId, orderId, exchangeId).with(seller).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"APPROVE","returnInstructions":"판매자 주소로 발송"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(patch(claimPath, storeId, orderId, exchangeId).with(seller).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"RECEIVE","restock":true}
                                """))
                .andExpect(status().isOk());
        mvc.perform(patch(claimPath, storeId, orderId, exchangeId).with(seller).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"SHIP_REPLACEMENT","carrier":"택배사","trackingNumber":"98765"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trackingNumber").value("98765"));
        mvc.perform(patch(buyerClaims + "/{claimId}", orderId, exchangeId).with(buyer)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"action":"CONFIRM_RECEIPT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
        assertThat(stockOf(navy)).isEqualTo(4);
        assertThat(stockOf(replacement)).isZero();
    }

    private ProductDetail detailFor(String sellerLoginId, int stock) {
        Member seller = memberRepository.save(Member.builder().name("판매자").phoneNumber("01012345678")
                .address("서울").loginId(sellerLoginId).password("x").role(Role.SELLER).build());
        Store store = storeRepository.save(Store.builder().name("상점").member(seller).build());
        Product product = productRepository.save(Product.builder().name("셔츠").code("SH-001").category("상의").price(9000L)
                .store(store).build());
        return productDetailRepository.save(ProductDetail.builder().size("M").stock(stock).price(10000L)
                .product(product).build());
    }

    private int stockOf(ProductDetail detail) {
        return productDetailRepository.findById(detail.getId()).orElseThrow().getStock();
    }

    private void buyer(String loginId) {
        memberRepository.save(Member.builder().name("구매자").phoneNumber("01012345678")
                .address("서울 집").loginId(loginId).password("x").role(Role.BUYER).build());
    }

    private RequestPostProcessor asBuyer(String loginId) {
        return jwt().jwt(token -> token.subject(loginId)).authorities(new SimpleGrantedAuthority("ROLE_BUYER"));
    }

    private ResultActions order(String loginId, Long detailId, int quantity) throws Exception {
        return mvc.perform(post("/api/orders").with(asBuyer(loginId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[{\"detailId\":%d,\"quantity\":%d}],\"receiverName\":\"홍길동\",\"receiverPhone\":\"01012345678\"}"
                        .formatted(detailId, quantity)));
    }
}
