package study.seunghyun.ecommerce.domain.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewUpdateRequest(@NotBlank @Size(max = 1000) String content) {
}
