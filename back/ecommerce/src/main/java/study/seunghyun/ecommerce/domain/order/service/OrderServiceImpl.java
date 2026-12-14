package study.seunghyun.ecommerce.domain.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.dto.*;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.product.domain.Product;
import study.seunghyun.ecommerce.domain.product.repository.ProductRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;
import study.seunghyun.ecommerce.global.PageResponse;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final MemberRepository memberRepository;
    private final ProductRepository productRepository;
    private final StoreAccess storeAccess;

    @Override
    public OrderResponse create(String loginId, OrderRequest request) {
        Member member = memberRepository.findByLoginId(loginId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (!member.isActive()) {
            throw new BusinessException(ErrorCode.ALREADY_WITHDRAWN);
        }
        List<Product> products = request.items().stream().map(item -> getOrderableProduct(item.productId())).toList();
        Store store = products.getFirst().getStore();
        if (products.stream().anyMatch(p -> !p.getStore().getId().equals(store.getId()))) {
            throw new BusinessException(ErrorCode.ORDER_MULTIPLE_STORES);
        }
        String address = request.address() == null || request.address().isBlank() ? member.getAddress() : request.address();
        Order order = Order.builder()
                .address(address)
                .receiverName(request.receiverName())
                .receiverPhone(request.receiverPhone())
                .member(member)
                .store(store)
                .build();
        for (int i = 0; i < products.size(); i++) {
            order.addItem(products.get(i), request.items().get(i).quantity());
        }
        orderRepository.save(order);
        flushChanges();
        return OrderResponse.from(order);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getMyOrders(String loginId, Pageable pageable) {
        return PageResponse.from(orderRepository.findByMemberLoginId(loginId, latestFirst(pageable)).map(OrderResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(String loginId, Long orderId) {
        return OrderResponse.from(getMyOwnOrder(loginId, orderId));
    }

    @Override
    public OrderResponse update(String loginId, Long orderId, OrderUpdateRequest request) {
        Order order = getMyOwnOrder(loginId, orderId);
        order.changeShippingInfo(request.address(), request.receiverName(), request.receiverPhone());
        return OrderResponse.from(order);
    }

    @Override
    public OrderResponse cancel(String loginId, Long orderId) {
        Order order = getMyOwnOrder(loginId, orderId);
        order.cancel();
        flushChanges();
        return OrderResponse.from(order);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getStoreOrders(String loginId, Long storeId, Pageable pageable) {
        storeAccess.requireActiveOwnedStore(loginId, storeId);
        return PageResponse.from(orderRepository.findByStoreId(storeId, latestFirst(pageable)).map(OrderResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getStoreOrder(String loginId, Long storeId, Long orderId) {
        return OrderResponse.from(getStoreOwnOrder(loginId, storeId, orderId));
    }

    @Override
    public OrderResponse changeStatus(String loginId, Long storeId, Long orderId, OrderStatusRequest request) {
        Order order = getStoreOwnOrder(loginId, storeId, orderId);
        order.changeStatus(request.status());
        return OrderResponse.from(order);
    }

    // 판매중지 상품, 비활성 상점의 상품은 주문 불가
    private Product getOrderableProduct(Long productId) {
        return productRepository.findById(productId)
                .filter(Product::isOnSale)
                .filter(p -> p.getStore().isActive())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    // 재고 변경은 상품 version을 올리므로, 같은 상품의 동시 주문·취소는 한 건만 성공
    private void flushChanges() {
        try {
            orderRepository.flush();
        } catch (OptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.PRODUCT_VERSION_CONFLICT);
        }
    }

    // 상품 목록과 같이 클라이언트 sort 값은 무시하고 최신순 고정
    private static Pageable latestFirst(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "id"));
    }

    // 남의 주문은 존재 여부도 숨기기 위해 NOT_FOUND로 응답
    private Order getMyOwnOrder(String loginId, Long orderId) {
        return orderRepository.findById(orderId)
                .filter(o -> o.isOrderedBy(loginId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
    }

    private Order getStoreOwnOrder(String loginId, Long storeId, Long orderId) {
        storeAccess.requireActiveOwnedStore(loginId, storeId);
        return orderRepository.findById(orderId)
                .filter(o -> o.getStore().getId().equals(storeId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
    }
}
