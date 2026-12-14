package study.seunghyun.ecommerce.domain.delivery.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import study.seunghyun.ecommerce.domain.delivery.service.DeliveryService;
import study.seunghyun.ecommerce.global.GlobalExceptionHandler;
import study.seunghyun.ecommerce.global.SecurityConfig;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// /api/stores/** 하위라 SELLER 전용 (SecurityConfig)
@WebMvcTest(DeliveryController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class DeliveryControllerSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean DeliveryService deliveryService;
    @MockitoBean UserDetailsService userDetailsService;

    SimpleGrantedAuthority buyer = new SimpleGrantedAuthority("ROLE_BUYER");
    SimpleGrantedAuthority seller = new SimpleGrantedAuthority("ROLE_SELLER");

    String statusBody = "{\"status\":\"SHIPPING\"}";

    @Test
    void 판매자는_배송_현황을_조회하고_바꿀_수_있고_구매자는_403() throws Exception {
        mvc.perform(get("/api/stores/1/orders/1/delivery").with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(patch("/api/stores/1/orders/1/delivery").with(jwt().authorities(seller))
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/stores/1/orders/1/delivery").with(jwt().authorities(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(statusBody))
                .andExpect(status().isForbidden());
    }

    @Test
    void 없는_상태값이면_400() throws Exception {
        mvc.perform(patch("/api/stores/1/orders/1/delivery").with(jwt().authorities(seller))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"UNKNOWN\"}"))
                .andExpect(status().isBadRequest());
    }
}
