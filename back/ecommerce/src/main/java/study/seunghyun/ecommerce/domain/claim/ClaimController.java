package study.seunghyun.ecommerce.domain.claim;

import jakarta.validation.Valid;
import study.seunghyun.ecommerce.domain.claim.ClaimCommands.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.claim.ClaimService.ClaimView;
import study.seunghyun.ecommerce.global.ApiResponse;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ClaimController {

    private static final String BUYER_PATH = "/api/orders/{orderId}/claims";
    private static final String SELLER_PATH = "/api/stores/{storeId}/orders/{orderId}/claims";

    private final ClaimService claims;

    @PostMapping(BUYER_PATH)
    public ApiResponse<ClaimView> request(Authentication user, @PathVariable long orderId,
                                          @RequestBody @Valid Request request) {
        return ApiResponse.ok(claims.request(user.getName(), orderId, request));
    }

    @GetMapping(BUYER_PATH)
    public ApiResponse<List<ClaimView>> buyerList(Authentication user, @PathVariable long orderId) {
        return ApiResponse.ok(claims.buyerList(user.getName(), orderId));
    }

    @PatchMapping(BUYER_PATH + "/{claimId}")
    public ApiResponse<ClaimView> buyerUpdate(Authentication user, @PathVariable long orderId,
                                              @PathVariable long claimId, @RequestBody @Valid BuyerUpdate request) {
        return ApiResponse.ok(claims.buyerUpdate(user.getName(), orderId, claimId, request.action()));
    }

    @GetMapping(SELLER_PATH)
    public ApiResponse<List<ClaimView>> sellerList(Authentication user, @PathVariable long storeId,
                                                   @PathVariable long orderId) {
        return ApiResponse.ok(claims.sellerList(user.getName(), storeId, orderId));
    }

    @PatchMapping(SELLER_PATH + "/{claimId}")
    public ApiResponse<ClaimView> sellerUpdate(Authentication user, @PathVariable long storeId,
                                               @PathVariable long orderId, @PathVariable long claimId,
                                               @RequestBody @Valid SellerUpdate request) {
        return ApiResponse.ok(claims.sellerUpdate(user.getName(), storeId, orderId, claimId, request));
    }
}
