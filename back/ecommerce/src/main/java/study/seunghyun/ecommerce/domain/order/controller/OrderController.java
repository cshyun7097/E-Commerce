package study.seunghyun.ecommerce.domain.order.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.order.dto.OrderRequest;
import study.seunghyun.ecommerce.domain.order.dto.OrderResponse;
import study.seunghyun.ecommerce.domain.order.dto.OrderUpdateRequest;
import study.seunghyun.ecommerce.domain.order.service.OrderService;
import study.seunghyun.ecommerce.global.ApiResponse;
import study.seunghyun.ecommerce.global.PageResponse;

// BUYER 전용 (SecurityConfig). 본인 주문만 조회·수정·취소 가능 (OrderServiceImpl)
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> create(Authentication authentication,
                                                             @RequestBody @Valid OrderRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.create(authentication.getName(), request)));
    }

    // ?page=0&size=20 (최대 100), 최신 주문부터
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> list(Authentication authentication,
                                                                       @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getMyOrders(authentication.getName(), pageable)));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> get(Authentication authentication, @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getMyOrder(authentication.getName(), orderId)));
    }

    @PutMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderResponse>> update(Authentication authentication,
                                                             @PathVariable Long orderId,
                                                             @RequestBody @Valid OrderUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.update(authentication.getName(), orderId, request)));
    }

    // 삭제 대신 취소 (주문 기록은 남김)
    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancel(Authentication authentication, @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.cancel(authentication.getName(), orderId)));
    }
}
