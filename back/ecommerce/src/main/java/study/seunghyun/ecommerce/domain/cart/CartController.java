package study.seunghyun.ecommerce.domain.cart;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import study.seunghyun.ecommerce.domain.order.dto.OrderResponse;
import study.seunghyun.ecommerce.domain.order.dto.OrderUpdateRequest;
import study.seunghyun.ecommerce.global.ApiResponse;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cart;

    @GetMapping
    public ApiResponse<List<CartService.CartLine>> list(Authentication user) {
        return ApiResponse.ok(cart.list(user.getName()));
    }

    @PutMapping("/items/{detailId}")
    public ApiResponse<CartService.CartLine> put(Authentication user, @PathVariable long detailId,
                                                 @RequestBody @Valid Quantity request) {
        return ApiResponse.ok(cart.put(user.getName(), detailId, request.quantity()));
    }

    @DeleteMapping("/items/{detailId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Authentication user, @PathVariable long detailId) {
        cart.remove(user.getName(), detailId);
    }

    @PostMapping("/stores/{storeId}/checkout")
    public ApiResponse<OrderResponse> checkout(Authentication user, @PathVariable long storeId,
                                                @RequestBody @Valid OrderUpdateRequest shipping) {
        return ApiResponse.ok(cart.checkout(user.getName(), storeId, shipping));
    }

    public record Quantity(@NotNull @Positive @Max(1000) Integer quantity) {}
}
