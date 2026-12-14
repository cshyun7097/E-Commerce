package study.seunghyun.ecommerce.domain.product.domain;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

@Embeddable
public record GarmentMeasurements(
        @Positive @DecimalMax("300") @Digits(integer = 3, fraction = 1) BigDecimal lengthCm,
        @Positive @DecimalMax("300") @Digits(integer = 3, fraction = 1) BigDecimal chestWidthCm,
        @Positive @DecimalMax("300") @Digits(integer = 3, fraction = 1) BigDecimal shoulderWidthCm,
        @Positive @DecimalMax("300") @Digits(integer = 3, fraction = 1) BigDecimal sleeveLengthCm,
        @Positive @DecimalMax("300") @Digits(integer = 3, fraction = 1) BigDecimal waistWidthCm,
        @Positive @DecimalMax("300") @Digits(integer = 3, fraction = 1) BigDecimal inseamCm) {
}
