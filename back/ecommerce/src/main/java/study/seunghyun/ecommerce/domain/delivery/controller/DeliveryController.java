package study.seunghyun.ecommerce.domain.delivery.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.delivery.dto.DeliveryResponse;
import study.seunghyun.ecommerce.domain.delivery.dto.DeliveryStatusRequest;
import study.seunghyun.ecommerce.domain.delivery.service.DeliveryService;
import study.seunghyun.ecommerce.global.ApiResponse;

// /api/stores/** 하위라 SELLER만 접근 가능 (SecurityConfig). 본인 상점의 주문만 (DeliveryServiceImpl)
// 구매자는 주문 조회 응답의 deliveryStatus로 확인
@RestController
@RequestMapping("/api/stores/{storeId}/orders/{orderId}/delivery")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;

    @GetMapping
    public ResponseEntity<ApiResponse<DeliveryResponse>> get(Authentication authentication,
                                                             @PathVariable Long storeId,
                                                             @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok(deliveryService.getStoreDelivery(authentication.getName(), storeId, orderId)));
    }

    // 배송중, 배송완료 처리 모두 이 API로 (순서대로만 가능)
    @PatchMapping
    public ResponseEntity<ApiResponse<DeliveryResponse>> changeStatus(Authentication authentication,
                                                                      @PathVariable Long storeId,
                                                                      @PathVariable Long orderId,
                                                                      @RequestBody @Valid DeliveryStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(deliveryService.changeStatus(authentication.getName(), storeId, orderId, request)));
    }
}
