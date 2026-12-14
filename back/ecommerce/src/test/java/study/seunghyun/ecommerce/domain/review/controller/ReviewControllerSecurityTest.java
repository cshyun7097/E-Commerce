package study.seunghyun.ecommerce.domain.review.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import study.seunghyun.ecommerce.domain.review.service.ReviewService;
import study.seunghyun.ecommerce.global.GlobalExceptionHandler;
import study.seunghyun.ecommerce.global.SecurityConfig;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// /api/reviews/** 는 BUYER, /api/stores/** 는 SELLER, /api/products/** 는 로그인한 회원 누구나 (SecurityConfig)
@WebMvcTest({ReviewController.class, ProductReviewController.class, StoreReviewController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ReviewControllerSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean ReviewService reviewService;
    @MockitoBean UserDetailsService userDetailsService;

    SimpleGrantedAuthority buyer = new SimpleGrantedAuthority("ROLE_BUYER");
    SimpleGrantedAuthority seller = new SimpleGrantedAuthority("ROLE_SELLER");

    @Test
    void 구매자는_전체_리뷰와_상품별_리뷰를_조회하고_상점_리뷰는_403() throws Exception {
        mvc.perform(get("/api/reviews").with(jwt().authorities(buyer))).andExpect(status().isOk());
        mvc.perform(get("/api/products/10/reviews").with(jwt().authorities(buyer))).andExpect(status().isOk());
        mvc.perform(get("/api/stores/1/reviews").with(jwt().authorities(buyer))).andExpect(status().isForbidden());
    }

    @Test
    void 판매자는_상점_리뷰를_조회하고_구매자용_리뷰_API는_403() throws Exception {
        mvc.perform(get("/api/stores/1/reviews").with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(get("/api/reviews").with(jwt().authorities(seller))).andExpect(status().isForbidden());
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        mvc.perform(get("/api/products/10/reviews")).andExpect(status().isUnauthorized());
    }
}
