package study.seunghyun.ecommerce.domain.claim;

import jakarta.validation.constraints.*;

public final class ClaimCommands {

    private ClaimCommands() {}

    public record Request(@NotNull @Positive Long itemId, @NotNull OrderClaim.Type type,
                          @NotNull @Positive @Max(1000) Integer quantity, @NotBlank @Size(max = 500) String reason,
                          @Positive Long replacementDetailId) {}

    public enum BuyerAction { CANCEL, CONFIRM_RECEIPT }
    public record BuyerUpdate(@NotNull BuyerAction action) {}

    public enum SellerAction { APPROVE, REJECT, RECEIVE, CONFIRM_REFUND, SHIP_REPLACEMENT, CONVERT_TO_RETURN }
    public record SellerUpdate(@NotNull SellerAction action, Boolean restock, @PositiveOrZero Long amount,
                               @Size(max = 50) String carrier, @Size(max = 50) String trackingNumber,
                               @Size(max = 500) String returnInstructions) {}
}
