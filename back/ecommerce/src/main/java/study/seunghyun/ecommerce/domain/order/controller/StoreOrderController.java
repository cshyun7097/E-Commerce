package study.seunghyun.ecommerce.domain.order.controller;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import study.seunghyun.ecommerce.domain.order.dto.PaymentAction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.order.dto.OrderResponse;
import study.seunghyun.ecommerce.domain.order.service.OrderService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// /api/stores/** 하위라 SELLER만 접근 가능 (SecurityConfig). 본인 상점의 주문만 (OrderServiceImpl)
@RestController
@RequestMapping("/api/stores/{storeId}/orders")
@RequiredArgsConstructor
public class StoreOrderController {

    private final OrderService orderService;

    @PatchMapping("/{orderId}/payment")
    public ApiResponse<OrderResponse> recordPayment(Authentication authentication, @PathVariable Long storeId,
                                                     @PathVariable Long orderId,
                                                     @RequestBody @Valid PaymentRequest request) {
        return ApiResponse.ok(orderService.recordPayment(authentication.getName(), storeId, orderId,
                request.action(), request.amount()));
    }

    public record PaymentRequest(@NotNull PaymentAction action, @PositiveOrZero Long amount) {}

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> list(Authentication authentication,
                                                                       @PathVariable Long storeId,
                                                                       @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getStoreOrders(authentication.getName(), storeId, pageable)));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> get(Authentication authentication,
                                                          @PathVariable Long storeId,
                                                          @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getStoreOrder(authentication.getName(), storeId, orderId)));
    }
}
