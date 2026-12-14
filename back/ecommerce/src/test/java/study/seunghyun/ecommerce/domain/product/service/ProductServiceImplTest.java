package study.seunghyun.ecommerce.domain.product.service;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductStatus;
import study.seunghyun.ecommerce.domain.product.dto.ProductRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductResponse;
import study.seunghyun.ecommerce.domain.product.dto.ProductUpdateRequest;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;
import study.seunghyun.ecommerce.global.PageResponse;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProductServiceImplTest {

    ProductRepository productRepository = mock(ProductRepository.class);
    StoreRepository storeRepository = mock(StoreRepository.class);
    StoreAccess storeAccess = new StoreAccess(storeRepository);
    ProductServiceImpl service = new ProductServiceImpl(productRepository, storeAccess,
            new ProductAccess(productRepository, storeAccess), mock(ApplicationEventPublisher.class));

    Member seller = Member.builder().name("판매자").phoneNumber("01012345678").address("서울")
            .loginId("seller1").password("x").role(Role.SELLER).build();
    Store store = Store.builder().name("옷가게").member(seller).build();
    ProductRequest request = ProductRequest.builder().name("셔츠").code("SH-001").description("흰 셔츠").price(10000L).build();

    ProductUpdateRequest updateRequest = new ProductUpdateRequest("셔츠", "SH-001", "흰 셔츠", 10000L, 0L);

    {
        ReflectionTestUtils.setField(store, "id", 1L);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
    }

    Product product(String code) {
        Product product = Product.builder().name("셔츠").code(code).store(store).build();
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        return product;
    }

    @Test
    void 본인_상점에_상품을_등록한다() {
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse response = service.create("seller1", 1L, request);

        assertThat(response.code()).isEqualTo("SH-001");
        assertThat(response.storeId()).isEqualTo(1L);
    }

    @Test
    void 남의_상점에는_상품을_등록할_수_없다() {
        assertThatThrownBy(() -> service.create("seller2", 1L, request))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_STORE_OWNER);
        verify(productRepository, never()).save(any());
    }

    @Test
    void 비활성_상점의_상품을_수정할_수_없다() {
        store.deactivate();

        assertThatThrownBy(() -> service.update("seller1", 1L, 10L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.STORE_NOT_FOUND);
        verifyNoInteractions(productRepository);
    }

    @Test
    void 탈퇴한_판매자는_상품을_삭제할_수_없다() {
        seller.withdraw();

        assertThatThrownBy(() -> service.delete("seller1", 1L, 10L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.ALREADY_WITHDRAWN);
        verifyNoInteractions(productRepository);
    }

    @Test
    void 같은_상점에_중복된_상품코드는_등록할_수_없다() {
        when(productRepository.existsByStoreIdAndCode(1L, "SH-001")).thenReturn(true);

        assertThatThrownBy(() -> service.create("seller1", 1L, request))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_PRODUCT_CODE);
    }

    @Test
    void 상품을_수정한다_코드가_같으면_중복검사를_하지_않는다() {
        product("SH-001");

        ProductResponse response = service.update("seller1", 1L, 10L, updateRequest);

        assertThat(response.description()).isEqualTo("흰 셔츠");
        verify(productRepository, never()).existsByStoreIdAndCode(any(), any());
    }

    @Test
    void 다른_상품의_코드로는_수정할_수_없다() {
        product("SH-999");
        when(productRepository.existsByStoreIdAndCode(1L, "SH-001")).thenReturn(true);

        assertThatThrownBy(() -> service.update("seller1", 1L, 10L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_PRODUCT_CODE);
    }

    @Test
    void 이전_버전으로는_상품을_수정할_수_없다() {
        Product product = product("SH-001");
        ReflectionTestUtils.setField(product, "version", 1L);

        assertThatThrownBy(() -> service.update("seller1", 1L, 10L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_VERSION_CONFLICT);
        verify(productRepository, never()).flush();
    }

    @Test
    void 수정_중_버전이_바뀌면_충돌로_처리한다() {
        product("SH-001");
        doThrow(new OptimisticLockingFailureException("stale version")).when(productRepository).flush();

        assertThatThrownBy(() -> service.update("seller1", 1L, 10L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_VERSION_CONFLICT);
    }

    @Test
    void 경로의_상점에_속하지_않은_상품은_찾을_수_없다() {
        Store other = Store.builder().name("다른가게").member(seller).build();
        ReflectionTestUtils.setField(other, "id", 2L);
        when(storeRepository.findById(2L)).thenReturn(Optional.of(other));
        product("SH-001");

        assertThatThrownBy(() -> service.delete("seller1", 2L, 10L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
        verify(productRepository, never()).delete(any());
    }

    @Test
    void 목록은_내_상점의_상품만_최신순으로_조회하고_클라이언트_정렬은_무시한다() {
        PageRequest expected = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));
        when(productRepository.findByStoreIdAndStatus(1L, ProductStatus.ON_SALE, expected))
                .thenReturn(new PageImpl<>(List.of(Product.builder().name("셔츠").code("SH-001").store(store).build()), expected, 1));

        PageResponse<ProductResponse> response = service.getProducts("seller1", 1L, PageRequest.of(0, 20, Sort.by("store.member.password")));

        assertThat(response.content()).extracting(ProductResponse::code).containsExactly("SH-001");
    }

    @Test
    void 남의_상점_상품은_조회할_수_없다() {
        product("SH-001");

        assertThatThrownBy(() -> service.getProducts("seller2", 1L, PageRequest.of(0, 20)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_STORE_OWNER);
        assertThatThrownBy(() -> service.get("seller2", 1L, 10L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_STORE_OWNER);
        verify(productRepository, never()).findByStoreIdAndStatus(any(), any(), any());
    }

    @Test
    void 개별_상품을_조회한다() {
        product("SH-001");

        assertThat(service.get("seller1", 1L, 10L).code()).isEqualTo("SH-001");
    }

    @Test
    void 사전_검사를_통과해도_DB_unique_제약에_걸리면_중복_코드로_응답한다() {
        when(productRepository.save(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> service.create("seller1", 1L, request))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_PRODUCT_CODE);

        product("SH-999");
        doThrow(new DataIntegrityViolationException("duplicate")).when(productRepository).flush();

        assertThatThrownBy(() -> service.update("seller1", 1L, 10L, updateRequest))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_PRODUCT_CODE);
    }

    @Test
    void 상품을_삭제하면_행은_남기고_판매중지한다() {
        Product product = product("SH-001");

        service.delete("seller1", 1L, 10L);

        assertThat(product.isOnSale()).isFalse();
        verify(productRepository, never()).delete(any());
        assertThatThrownBy(() -> service.get("seller1", 1L, 10L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
    }

    @Test
    void 구매자는_활성_상점의_판매중_상품만_조회한다() {
        Product product = product("SH-001");
        PageRequest expected = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"));
        when(productRepository.findByStoreIdAndStatus(1L, ProductStatus.ON_SALE, expected))
                .thenReturn(new PageImpl<>(List.of(product), expected, 1));

        assertThat(service.getActiveProducts(1L, PageRequest.of(0, 20)).content()).hasSize(1);
        assertThat(service.getActiveProduct(10L).code()).isEqualTo("SH-001");

        product.stopSale();
        assertThatThrownBy(() -> service.getActiveProduct(10L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
        store.deactivate();
        assertThatThrownBy(() -> service.getActiveProducts(1L, PageRequest.of(0, 20)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.STORE_NOT_FOUND);
    }
}
