package study.seunghyun.ecommerce.domain.cart;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.order.dto.OrderItemRequest;
import study.seunghyun.ecommerce.domain.order.dto.OrderRequest;
import study.seunghyun.ecommerce.domain.order.dto.OrderResponse;
import study.seunghyun.ecommerce.domain.order.dto.OrderUpdateRequest;
import study.seunghyun.ecommerce.domain.order.service.OrderService;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.repository.ProductDetailRepository;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    private final CartRepository carts;
    private final MemberRepository members;
    private final ProductDetailRepository details;
    private final OrderService orders;

    @Transactional(readOnly = true)
    public List<CartLine> list(String loginId) {
        Member member = members.findByLoginId(loginId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        member.requireActive();
        return carts.findByMemberIdOrderByIdAsc(member.getId()).stream().map(CartLine::from).toList();
    }

    public CartLine put(String loginId, long detailId, int quantity) {
        Member member = lockMember(loginId);
        ProductDetail detail = details.findById(detailId)
                .filter(d -> d.getProduct().isOnSale() && d.getProduct().getStore().isActive())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_DETAIL_NOT_FOUND));
        CartItem item = carts.findByMemberIdAndDetailId(member.getId(), detailId)
                .orElseGet(() -> new CartItem(member, detail));
        item.changeQuantity(quantity);
        return CartLine.from(carts.save(item));
    }

    public void remove(String loginId, long detailId) {
        Member member = lockMember(loginId);
        carts.findByMemberIdAndDetailId(member.getId(), detailId).ifPresent(carts::delete);
    }

    public OrderResponse checkout(String loginId, long storeId, OrderUpdateRequest shipping) {
        Member member = lockMember(loginId);
        List<CartItem> lines = carts.findByMemberIdAndDetailProductStoreIdOrderByDetailIdAsc(member.getId(), storeId);
        if (lines.isEmpty()) {
            throw new BusinessException(ErrorCode.CART_EMPTY);
        }
        if (lines.size() > 50) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        List<OrderItemRequest> items = lines.stream()
                .map(line -> new OrderItemRequest(line.getDetail().getId(), line.getQuantity())).toList();
        OrderResponse order = orders.create(loginId,
                new OrderRequest(items, shipping.address(), shipping.receiverName(), shipping.receiverPhone()));
        carts.deleteAll(lines);
        return order;
    }

    private Member lockMember(String loginId) {
        Member member = members.lockByLoginId(loginId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        member.requireActive();
        return member;
    }

    public record CartLine(Long detailId, Long storeId, Long productId, String productName, String color,
                           String size, int quantity, long price, boolean available) {

        static CartLine from(CartItem item) {
            var detail = item.getDetail();
            var product = detail.getProduct();
            var store = product.getStore();
            boolean available = store.isActive() && product.isOnSale() && detail.getStock() >= item.getQuantity();
            return new CartLine(detail.getId(), store.getId(), product.getId(), product.getName(),
                    detail.getColor(), detail.getSize(), item.getQuantity(), detail.getPrice(), available);
        }
    }
}
