package study.seunghyun.ecommerce.domain.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.domain.OrderItem;
import study.seunghyun.ecommerce.domain.order.dto.*;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.repository.ProductDetailRepository;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;
import study.seunghyun.ecommerce.global.PageResponse;
import study.seunghyun.ecommerce.global.Paging;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final MemberRepository memberRepository;
    private final ProductDetailRepository productDetailRepository;
    private final StoreAccess storeAccess;

    @Override
    public OrderResponse create(String loginId, OrderRequest request) {
        Member member = memberRepository.findByLoginId(loginId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        member.requireActive();
        List<ProductDetail> details = request.items().stream().map(item -> getOrderableDetail(item.detailId())).toList();
        Store store = details.getFirst().getProduct().getStore();
        if (details.stream().anyMatch(d -> !d.getProduct().getStore().getId().equals(store.getId()))) {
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
        order.awaitPayment();
        for (int i = 0; i < details.size(); i++) {
            int quantity = request.items().get(i).quantity();
            // 재고가 부족하면 0건 갱신. 예외로 트랜잭션이 롤백되어 앞에서 차감한 사이즈도 되돌아감
            if (productDetailRepository.decreaseStock(details.get(i).getId(), quantity) == 0) {
                throw new BusinessException(ErrorCode.OUT_OF_STOCK);
            }
            order.addItem(details.get(i), quantity);
        }
        return OrderResponse.from(orderRepository.save(order));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getMyOrders(String loginId, Pageable pageable) {
        return PageResponse.from(orderRepository.findByMemberLoginId(loginId, Paging.latestFirst(pageable)).map(OrderResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(String loginId, Long orderId) {
        return OrderResponse.from(getMyOwnOrder(loginId, orderId));
    }

    @Override
    public OrderResponse update(String loginId, Long orderId, OrderUpdateRequest request) {
        Order order = getMyOwnOrder(loginId, orderId);
        order.getMember().requireActive();
        order.changeShippingInfo(request.address(), request.receiverName(), request.receiverPhone());
        return OrderResponse.from(order);
    }

    @Override
    public OrderResponse recordPayment(String loginId, Long storeId, Long orderId, PaymentAction action, Long amount) {
        Order order = getStoreOwnOrder(loginId, storeId, orderId);
        if (action != PaymentAction.FAIL && amount == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        switch (action) {
            case CONFIRM -> order.confirmPayment(amount);
            case FAIL -> order.failPayment();
            case CONFIRM_REFUND -> order.confirmRefund(amount);
        }
        orderRepository.flush();
        return OrderResponse.from(order);
    }

    @Override
    public OrderResponse cancel(String loginId, Long orderId) {
        Order order = getMyOwnOrder(loginId, orderId);
        order.getMember().requireActive();
        order.cancel();
        for (OrderItem item : order.getItems()) {
            if (item.getDetail() != null) {
                productDetailRepository.increaseStock(item.getDetail().getId(), item.getQuantity());
            }
        }
        // 판매자의 배송 상태 변경과 동시에 일어나면 배송 정보 version 충돌로 한쪽만 성공 (재고 복구도 함께 롤백)
        try {
            orderRepository.flush();
        } catch (OptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.DELIVERY_VERSION_CONFLICT);
        }
        return OrderResponse.from(order);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getStoreOrders(String loginId, Long storeId, Pageable pageable) {
        storeAccess.requireOwnedStore(loginId, storeId);
        return PageResponse.from(orderRepository.findByStoreId(storeId, Paging.latestFirst(pageable)).map(OrderResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getStoreOrder(String loginId, Long storeId, Long orderId) {
        return OrderResponse.from(getStoreOwnOrder(loginId, storeId, orderId));
    }

    // 판매중지 상품, 비활성 상점의 상품은 주문 불가
    private ProductDetail getOrderableDetail(Long detailId) {
        return productDetailRepository.findById(detailId)
                .filter(d -> d.getProduct().isOnSale())
                .filter(d -> d.getProduct().getStore().isActive())
                .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    // 남의 주문은 존재 여부도 숨기기 위해 NOT_FOUND로 응답
    private Order getMyOwnOrder(String loginId, Long orderId) {
        return orderRepository.findById(orderId)
                .filter(o -> o.isOrderedBy(loginId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
    }

    private Order getStoreOwnOrder(String loginId, Long storeId, Long orderId) {
        storeAccess.requireOwnedStore(loginId, storeId);
        return orderRepository.findById(orderId)
                .filter(o -> o.getStore().getId().equals(storeId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
    }
}
