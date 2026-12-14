package study.seunghyun.ecommerce.domain.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 배송지 정보만 수정. 상품·수량을 바꾸려면 취소 후 다시 주문
public record OrderUpdateRequest(@NotBlank @Size(max = 255) String address,
                                 @NotBlank @Size(max = 50) String receiverName,
                                 @NotBlank @Pattern(regexp = "^01\\d-?\\d{3,4}-?\\d{4}$", message = "전화번호 형식이 올바르지 않습니다.") String receiverPhone) {
}
