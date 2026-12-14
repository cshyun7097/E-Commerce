package study.seunghyun.ecommerce.domain.order.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import study.seunghyun.ecommerce.domain.order.service.OrderService;
import study.seunghyun.ecommerce.global.GlobalExceptionHandler;
import study.seunghyun.ecommerce.global.SecurityConfig;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// /api/orders/** 는 BUYER 전용, /api/stores/{storeId}/orders/** 는 SELLER 전용 (SecurityConfig)
@WebMvcTest({OrderController.class, StoreOrderController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class OrderControllerSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean OrderService orderService;
    @MockitoBean UserDetailsService userDetailsService;

    SimpleGrantedAuthority buyer = new SimpleGrantedAuthority("ROLE_BUYER");
    SimpleGrantedAuthority seller = new SimpleGrantedAuthority("ROLE_SELLER");

    String body = "{\"items\":[{\"productId\":10,\"quantity\":2}],\"receiverName\":\"홍길동\",\"receiverPhone\":\"010-1234-5678\"}";
    String updateBody = "{\"address\":\"부산\",\"receiverName\":\"김철수\",\"receiverPhone\":\"01099998888\"}";
    String statusBody = "{\"status\":\"SHIPPING\"}";

    @Test
    void 구매자는_주문을_생성_조회_수정_취소할_수_있다() throws Exception {
        mvc.perform(post("/api/orders").with(jwt().authorities(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(get("/api/orders").with(jwt().authorities(buyer))).andExpect(status().isOk());
        mvc.perform(get("/api/orders/1").with(jwt().authorities(buyer))).andExpect(status().isOk());
        mvc.perform(put("/api/orders/1").with(jwt().authorities(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk());
        mvc.perform(post("/api/orders/1/cancel").with(jwt().authorities(buyer))).andExpect(status().isOk());
    }

    @Test
    void 판매자는_구매자_주문_API에_403() throws Exception {
        mvc.perform(post("/api/orders").with(jwt().authorities(seller))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get("/api/orders").with(jwt().authorities(seller))).andExpect(status().isForbidden());
        mvc.perform(post("/api/orders/1/cancel").with(jwt().authorities(seller))).andExpect(status().isForbidden());
    }

    @Test
    void 판매자는_상점_주문을_조회하고_상태를_바꿀_수_있고_구매자는_403() throws Exception {
        mvc.perform(get("/api/stores/1/orders").with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(get("/api/stores/1/orders/1").with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(patch("/api/stores/1/orders/1/status").with(jwt().authorities(seller))
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody))
                .andExpect(status().isOk());
        mvc.perform(get("/api/stores/1/orders").with(jwt().authorities(buyer))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/stores/1/orders/1/status").with(jwt().authorities(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody))
                .andExpect(status().isForbidden());
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 주문상품이_없거나_수량이_범위를_벗어나거나_없는_상태값이면_400() throws Exception {
        mvc.perform(post("/api/orders").with(jwt().authorities(buyer)).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("[{\"productId\":10,\"quantity\":2}]", "[]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        mvc.perform(post("/api/orders").with(jwt().authorities(buyer)).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("\"quantity\":2", "\"quantity\":1001")))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/stores/1/orders/1/status").with(jwt().authorities(seller))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"UNKNOWN\"}"))
                .andExpect(status().isBadRequest());
    }
}
