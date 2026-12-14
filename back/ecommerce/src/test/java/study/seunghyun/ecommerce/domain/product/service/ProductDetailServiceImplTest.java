package study.seunghyun.ecommerce.domain.product.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.domain.Role;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailRequest;
import study.seunghyun.ecommerce.domain.product.dto.ProductDetailUpdateRequest;
import study.seunghyun.ecommerce.domain.product.repository.ProductDetailRepository;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProductDetailServiceImplTest {

    ProductDetailRepository productDetailRepository = mock(ProductDetailRepository.class);
    ProductRepository productRepository = mock(ProductRepository.class);
    StoreRepository storeRepository = mock(StoreRepository.class);
    ProductDetailServiceImpl service = new ProductDetailServiceImpl(productDetailRepository,
            new ProductAccess(productRepository, new StoreAccess(storeRepository)));

    Member seller = Member.builder().name("판매자").phoneNumber("01012345678").address("서울")
            .loginId("seller1").password("x").role(Role.SELLER).build();
    Store store = Store.builder().name("옷가게").member(seller).build();
    Product product = Product.builder().name("셔츠").code("SH-001").store(store).build();
    ProductDetail detail = ProductDetail.builder().size("M").stock(10).price(20000).product(product).build();
    ProductDetailUpdateRequest request = new ProductDetailUpdateRequest(" l ", 5, 25000L, 0L);

    {
        ReflectionTestUtils.setField(store, "id", 1L);
        ReflectionTestUtils.setField(product, "id", 10L);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(productDetailRepository.findById(100L)).thenReturn(Optional.of(detail));
    }

    @Test
    void 본인_상품에_상세정보를_등록한다() {
        when(productDetailRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = service.create("seller1", 1L, 10L, new ProductDetailRequest(" l ", 5, 25000L));

        assertThat(response.size()).isEqualTo("L");
        assertThat(response.productId()).isEqualTo(10L);
    }

    @Test
    void 남의_상점_상품의_상세정보는_수정_삭제할_수_없다() {
        assertThatThrownBy(() -> service.update("seller2", 1L, 10L, 100L, request))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_STORE_OWNER);
        assertThatThrownBy(() -> service.delete("seller2", 1L, 10L, 100L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_STORE_OWNER);
        verify(productDetailRepository, never()).delete(any());
        assertThat(detail.getSize()).isEqualTo("M");
    }

    @Test
    void 다른_상점의_상품_id로는_접근할_수_없다() {
        Store other = Store.builder().name("내 다른 상점").member(seller).build();
        ReflectionTestUtils.setField(other, "id", 2L);
        when(storeRepository.findById(2L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.get("seller1", 2L, 10L, 100L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
    }

    @Test
    void 다른_상품의_상세정보_id로는_접근할_수_없다() {
        Product another = Product.builder().name("바지").code("PT-001").store(store).build();
        ReflectionTestUtils.setField(another, "id", 11L);
        when(productRepository.findById(11L)).thenReturn(Optional.of(another));

        assertThatThrownBy(() -> service.delete("seller1", 1L, 11L, 100L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_DETAIL_NOT_FOUND);
        verify(productDetailRepository, never()).delete(any());
    }

    @Test
    void 사이즈는_공백을_지우고_대문자로_저장한다() {
        service.update("seller1", 1L, 10L, 100L, request);

        assertThat(detail.getSize()).isEqualTo("L");
    }

    @Test
    void 같은_상품에_중복_사이즈로_수정하면_충돌() {
        doThrow(new DataIntegrityViolationException("duplicate key violates \"uk_product_detail_product_id_size\"")).when(productDetailRepository).flush();

        assertThatThrownBy(() -> service.update("seller1", 1L, 10L, 100L, request))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_PRODUCT_SIZE);
    }

    @Test
    void 사이즈_중복이_아닌_제약_위반은_그대로_던진다() {
        doThrow(new DataIntegrityViolationException("violates foreign key constraint")).when(productDetailRepository).flush();

        assertThatThrownBy(() -> service.update("seller1", 1L, 10L, 100L, request))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 비활성_상점의_상품_상세정보는_구매자에게_보이지_않는다() {
        store.deactivate();

        assertThatThrownBy(() -> service.getActiveProductDetails(10L))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
        verify(productDetailRepository, never()).findByProductIdOrderByIdAsc(any());
    }
}
