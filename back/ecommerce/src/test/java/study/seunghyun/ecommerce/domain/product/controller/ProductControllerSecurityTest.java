package study.seunghyun.ecommerce.domain.product.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import study.seunghyun.ecommerce.domain.product.service.ProductService;
import study.seunghyun.ecommerce.domain.search.controller.SearchController;
import study.seunghyun.ecommerce.domain.search.service.ProductSearchService;
import study.seunghyun.ecommerce.global.GlobalExceptionHandler;
import study.seunghyun.ecommerce.global.SecurityConfig;


import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// /api/stores/** 규칙으로 상품 API도 SELLER 전용 (SecurityConfig)
@WebMvcTest({ProductController.class, ProductPublicController.class, SearchController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ProductControllerSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean ProductService productService;
    @MockitoBean ProductSearchService productSearchService;
    @MockitoBean UserDetailsService userDetailsService;

    String body = "{\"name\":\"셔츠\",\"code\":\"SH-001\",\"description\":\"흰 셔츠\",\"price\":10000}";

    String updateBody = body.replace("}", ",\"version\":0}");

    @Test
    void 비회원은_상품_목록과_상세를_조회하고_검색할_수_있다() throws Exception {
        mvc.perform(get("/api/products").param("storeId", "1")).andExpect(status().isOk());
        mvc.perform(get("/api/products/10")).andExpect(status().isOk());
        mvc.perform(get("/api/search/products").param("keyword", "셔츠")).andExpect(status().isOk());
        mvc.perform(get("/api/stores/1/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void 판매자는_상품을_등록_수정_삭제할_수_있다() throws Exception {
        SimpleGrantedAuthority seller = new SimpleGrantedAuthority("ROLE_SELLER");
        mvc.perform(post("/api/stores/1/products").with(jwt().authorities(seller))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(put("/api/stores/1/products/10").with(jwt().authorities(seller))
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/stores/1/products/10").with(jwt().authorities(seller)))
                .andExpect(status().isOk());
    }

    @Test
    void 수정_요청에_버전이_없으면_400() throws Exception {
        mvc.perform(put("/api/stores/1/products/10")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SELLER")))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 구매자는_403() throws Exception {
        SimpleGrantedAuthority buyer = new SimpleGrantedAuthority("ROLE_BUYER");
        mvc.perform(post("/api/stores/1/products").with(jwt().authorities(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(put("/api/stores/1/products/10").with(jwt().authorities(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/stores/1/products/10").with(jwt().authorities(buyer)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 상품_조회도_판매자만_할_수_있다() throws Exception {
        SimpleGrantedAuthority seller = new SimpleGrantedAuthority("ROLE_SELLER");
        SimpleGrantedAuthority buyer = new SimpleGrantedAuthority("ROLE_BUYER");
        mvc.perform(get("/api/stores/1/products").with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(get("/api/stores/1/products/10").with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(get("/api/stores/1/products").with(jwt().authorities(buyer))).andExpect(status().isForbidden());
        mvc.perform(get("/api/stores/1/products/10").with(jwt().authorities(buyer))).andExpect(status().isForbidden());
    }

    @Test
    void 로그인하지_않으면_401() throws Exception {
        mvc.perform(post("/api/stores/1/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 상품코드가_비어있으면_400() throws Exception {
        mvc.perform(post("/api/stores/1/products").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SELLER")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"셔츠\",\"code\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }
}
