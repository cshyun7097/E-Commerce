package study.seunghyun.ecommerce.domain.order.service;

import org.springframework.data.domain.Pageable;
import study.seunghyun.ecommerce.domain.order.dto.OrderRequest;
import study.seunghyun.ecommerce.domain.order.dto.OrderResponse;
import study.seunghyun.ecommerce.domain.order.dto.OrderUpdateRequest;
import study.seunghyun.ecommerce.domain.order.dto.PaymentAction;
import study.seunghyun.ecommerce.global.PageResponse;

public interface OrderService {

    OrderResponse create(String loginId, OrderRequest request);

    PageResponse<OrderResponse> getMyOrders(String loginId, Pageable pageable);

    OrderResponse getMyOrder(String loginId, Long orderId);

    OrderResponse update(String loginId, Long orderId, OrderUpdateRequest request);

    OrderResponse recordPayment(String loginId, Long storeId, Long orderId, PaymentAction action, Long amount);

    OrderResponse cancel(String loginId, Long orderId);

    PageResponse<OrderResponse> getStoreOrders(String loginId, Long storeId, Pageable pageable);

    OrderResponse getStoreOrder(String loginId, Long storeId, Long orderId);
}
