package study.seunghyun.ecommerce.domain.claim;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.delivery.domain.DeliveryStatus;
import study.seunghyun.ecommerce.domain.order.domain.Order;
import study.seunghyun.ecommerce.domain.order.domain.OrderItem;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.product.domain.ProductDetail;
import study.seunghyun.ecommerce.domain.product.repository.ProductDetailRepository;
import study.seunghyun.ecommerce.domain.store.service.StoreAccess;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import static study.seunghyun.ecommerce.domain.claim.OrderClaim.Status.*;
import static study.seunghyun.ecommerce.domain.claim.OrderClaim.Type.EXCHANGE;
import static study.seunghyun.ecommerce.domain.claim.OrderClaim.Type.RETURN;

@Service
@RequiredArgsConstructor
@Transactional
public class ClaimService {

    private final OrderRepository orders;
    private final ClaimRepository claims;
    private final ProductDetailRepository details;
    private final StoreAccess stores;

    public ClaimView request(String loginId, long orderId, ClaimCommands.Request request) {
        Order order = buyerOrder(loginId, orderId, true);
        order.getMember().requireActive();
        if (order.getDelivery() == null || order.getDelivery().getStatus() != DeliveryStatus.DELIVERED) {
            throw new BusinessException(ErrorCode.INVALID_CLAIM);
        }
        OrderItem item = order.getItems().stream().filter(line -> Objects.equals(line.getId(), request.itemId()))
                .findFirst().orElseThrow(() -> new BusinessException(ErrorCode.ORDER_ITEM_NOT_FOUND));
        long claimed = claims.claimedQuantity(item.getId(), List.of(REJECTED, CANCELED));
        if (claimed + request.quantity() > item.getQuantity()) {
            throw new BusinessException(ErrorCode.INVALID_CLAIM);
        }
        if (request.type() == EXCHANGE) {
            replacement(item, request.replacementDetailId());
        } else if (request.replacementDetailId() != null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return ClaimView.from(claims.save(new OrderClaim(item, request.type(), request.quantity(),
                request.reason().strip(), request.replacementDetailId())));
    }

    @Transactional(readOnly = true)
    public List<ClaimView> buyerList(String loginId, long orderId) {
        buyerOrder(loginId, orderId, false);
        return list(orderId);
    }

    @Transactional(readOnly = true)
    public List<ClaimView> sellerList(String loginId, long storeId, long orderId) {
        sellerOrder(loginId, storeId, orderId, false);
        return list(orderId);
    }

    public ClaimView buyerUpdate(String loginId, long orderId, long claimId, ClaimCommands.BuyerAction action) {
        buyerOrder(loginId, orderId, true).getMember().requireActive();
        OrderClaim claim = find(orderId, claimId);
        switch (action) {
            case CANCEL -> claim.transition(REQUESTED, CANCELED);
            case CONFIRM_RECEIPT -> claim.transition(SHIPPED, COMPLETED);
        }
        return ClaimView.from(claim);
    }

    public ClaimView sellerUpdate(String loginId, long storeId, long orderId, long claimId,
                                  ClaimCommands.SellerUpdate request) {
        sellerOrder(loginId, storeId, orderId, true);
        OrderClaim claim = find(orderId, claimId);
        switch (request.action()) {
            case APPROVE -> {
                if (request.returnInstructions() == null || request.returnInstructions().isBlank()) {
                    throw new BusinessException(ErrorCode.INVALID_INPUT);
                }
                claim.approve(request.returnInstructions());
            }
            case REJECT -> claim.transition(REQUESTED, REJECTED);
            case RECEIVE -> {
                claim.transition(APPROVED, claim.getType() == RETURN ? REFUND_PENDING : RECEIVED);
                if (Boolean.TRUE.equals(request.restock()) && claim.getItem().getDetail() != null) {
                    details.increaseStock(claim.getItem().getDetail().getId(), claim.getQuantity());
                }
            }
            case CONVERT_TO_RETURN -> claim.convertToReturn();
            case CONFIRM_REFUND -> {
                if (!Objects.equals(request.amount(), claim.refundAmount())) {
                    throw new BusinessException(ErrorCode.INVALID_PAYMENT);
                }
                claim.transition(REFUND_PENDING, COMPLETED);
            }
            case SHIP_REPLACEMENT -> {
                if (request.carrier() == null || request.carrier().isBlank()
                        || request.trackingNumber() == null || request.trackingNumber().isBlank()) {
                    throw new BusinessException(ErrorCode.INVALID_INPUT);
                }
                claim.ship(request.carrier(), request.trackingNumber());
                ProductDetail detail = replacement(claim.getItem(), claim.getReplacementDetailId());
                if (details.decreaseStock(detail.getId(), claim.getQuantity()) == 0) {
                    throw new BusinessException(ErrorCode.OUT_OF_STOCK);
                }
            }
        }
        return ClaimView.from(claim);
    }

    private ProductDetail replacement(OrderItem item, Long detailId) {
        if (detailId == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return details.findById(detailId)
                .filter(d -> d.getProduct().getId().equals(item.getProduct().getId()))
                .filter(d -> d.getProduct().isOnSale())
                .filter(d -> d.getPrice() == item.getPrice())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CLAIM));
    }

    private List<ClaimView> list(long orderId) {
        return claims.findByItemOrderIdOrderByIdDesc(orderId).stream().map(ClaimView::from).toList();
    }

    private OrderClaim find(long orderId, long claimId) {
        return claims.findByIdAndItemOrderId(claimId, orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CLAIM_NOT_FOUND));
    }

    private Order buyerOrder(String loginId, long orderId, boolean lock) {
        Order order = order(orderId, lock);
        if (!order.isOrderedBy(loginId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private void sellerOrder(String loginId, long storeId, long orderId, boolean lock) {
        stores.requireOwnedStore(loginId, storeId);
        if (!order(orderId, lock).getStore().getId().equals(storeId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
    }

    private Order order(long orderId, boolean lock) {
        return (lock ? orders.lockById(orderId) : orders.findById(orderId))
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
    }

    public record ClaimView(Long id, Long itemId, OrderClaim.Type type, OrderClaim.Status status,
                            int quantity, String reason, Long replacementDetailId, long refundAmount,
                            String carrier, String trackingNumber, String returnInstructions, Instant createdAt) {

        static ClaimView from(OrderClaim claim) {
            return new ClaimView(claim.getId(), claim.getItem().getId(), claim.getType(), claim.getStatus(),
                    claim.getQuantity(), claim.getReason(), claim.getReplacementDetailId(), claim.refundAmount(),
                    claim.getCarrier(), claim.getTrackingNumber(), claim.getReturnInstructions(), claim.getCreatedAt());
        }
    }
}
