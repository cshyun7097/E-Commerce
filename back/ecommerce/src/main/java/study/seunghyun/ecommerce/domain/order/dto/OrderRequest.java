package study.seunghyun.ecommerce.domain.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;

import java.util.List;

// 가격은 받지 않고 서버가 사이즈별 가격으로 계산. address를 비우면 회원 주소로 배송
@Builder
public record OrderRequest(@NotEmpty @Size(max = 50) @Valid List<OrderItemRequest> items,
                           @Size(max = 255) String address,
                           @NotBlank @Size(max = 50) String receiverName,
                           @NotBlank @Pattern(regexp = "^01\\d-?\\d{3,4}-?\\d{4}$", message = "전화번호 형식이 올바르지 않습니다.") String receiverPhone) {
}
