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
import study.seunghyun.ecommerce.domain.product.service.ProductDetailService;
import study.seunghyun.ecommerce.global.GlobalExceptionHandler;
import study.seunghyun.ecommerce.global.SecurityConfig;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 관리 API는 /api/stores/** 규칙으로 SELLER 전용, 구매자용 조회는 /api/products/** 로 로그인 회원 누구나
@WebMvcTest({ProductDetailController.class, ProductDetailPublicController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ProductDetailControllerSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean ProductDetailService productDetailService;
    @MockitoBean UserDetailsService userDetailsService;

    SimpleGrantedAuthority seller = new SimpleGrantedAuthority("ROLE_SELLER");
    SimpleGrantedAuthority buyer = new SimpleGrantedAuthority("ROLE_BUYER");
    String body = "{\"size\":\"M\",\"stock\":10,\"price\":20000}";
    String updateBody = "{\"size\":\"M\",\"stock\":10,\"price\":20000,\"version\":0}";
    String base = "/api/stores/1/products/10/details";

    @Test
    void 판매자는_상세정보를_관리할_수_있다() throws Exception {
        mvc.perform(post(base).with(jwt().authorities(seller)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(get(base).with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(get(base + "/100").with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(put(base + "/100").with(jwt().authorities(seller)).contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk());
        mvc.perform(delete(base + "/100").with(jwt().authorities(seller))).andExpect(status().isOk());
    }

    @Test
    void 수정_요청에_버전이_없으면_400() throws Exception {
        mvc.perform(put(base + "/100").with(jwt().authorities(seller))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 구매자는_관리_API에_403() throws Exception {
        mvc.perform(post(base).with(jwt().authorities(buyer)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get(base).with(jwt().authorities(buyer))).andExpect(status().isForbidden());
        mvc.perform(put(base + "/100").with(jwt().authorities(buyer)).contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isForbidden());
        mvc.perform(delete(base + "/100").with(jwt().authorities(buyer))).andExpect(status().isForbidden());
    }

    @Test
    void 구매자용_조회는_로그인_회원_누구나_가능하다() throws Exception {
        mvc.perform(get("/api/products/10/details").with(jwt().authorities(buyer))).andExpect(status().isOk());
        mvc.perform(get("/api/products/10/details").with(jwt().authorities(seller))).andExpect(status().isOk());
        mvc.perform(get("/api/products/10/details")).andExpect(status().isUnauthorized());
    }

    @Test
    void 가격_재고가_음수거나_상한을_넘으면_400() throws Exception {
        for (String invalid : new String[]{
                "{\"size\":\"M\",\"stock\":-1,\"price\":20000}",
                "{\"size\":\"M\",\"stock\":1000001,\"price\":20000}",
                "{\"size\":\"M\",\"stock\":10,\"price\":100000001}",
                "{\"size\":\" \",\"stock\":10,\"price\":20000}"}) {
            mvc.perform(post(base).with(jwt().authorities(seller)).contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        }
    }
}
