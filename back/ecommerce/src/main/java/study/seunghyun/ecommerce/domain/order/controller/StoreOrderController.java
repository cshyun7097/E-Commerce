package study.seunghyun.ecommerce.domain.order.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.order.dto.OrderResponse;
import study.seunghyun.ecommerce.domain.order.dto.OrderStatusRequest;
import study.seunghyun.ecommerce.domain.order.service.OrderService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// /api/stores/** 하위라 SELLER만 접근 가능 (SecurityConfig). 본인 상점의 주문만 (OrderServiceImpl)
@RestController
@RequestMapping("/api/stores/{storeId}/orders")
@RequiredArgsConstructor
public class StoreOrderController {

    private final OrderService orderService;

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

    @PatchMapping("/{orderId}/status")
    public ResponseEntity<ApiResponse<OrderResponse>> changeStatus(Authentication authentication,
                                                                   @PathVariable Long storeId,
                                                                   @PathVariable Long orderId,
                                                                   @RequestBody @Valid OrderStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.changeStatus(authentication.getName(), storeId, orderId, request)));
    }
}
