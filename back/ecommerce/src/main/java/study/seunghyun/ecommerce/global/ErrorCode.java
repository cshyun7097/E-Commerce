package study.seunghyun.ecommerce.global;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    ORDER_MULTIPLE_STORES(HttpStatus.BAD_REQUEST, "한 주문에는 한 상점의 상품만 담을 수 있습니다."),
    WRONG_PASSWORD(HttpStatus.BAD_REQUEST, "비밀번호가 일치하지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 일치하지 않습니다."),
    ACCOUNT_LOCKED(HttpStatus.UNAUTHORIZED, "로그인 5회 실패로 계정이 10분간 잠겼습니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 리프레시 토큰입니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "권한이 없습니다."),
    NOT_STORE_OWNER(HttpStatus.FORBIDDEN, "본인 상점만 관리할 수 있습니다."),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 회원입니다."),
    STORE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 상점입니다."),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 상품입니다."),
    PRODUCT_DETAIL_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 상품 상세정보입니다."),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 주문입니다."),
    ORDER_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "주문에 포함되지 않은 상품입니다."),
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 리뷰입니다."),
    DELIVERY_NOT_FOUND(HttpStatus.NOT_FOUND, "배송 정보가 없습니다."),
    DUPLICATE_LOGIN_ID(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다."),
    DUPLICATE_PRODUCT_CODE(HttpStatus.CONFLICT, "이미 사용 중인 상품코드입니다."),
    DUPLICATE_PRODUCT_SIZE(HttpStatus.CONFLICT, "이미 등록된 색상과 사이즈 조합입니다."),
    PRODUCT_DETAIL_VERSION_CONFLICT(HttpStatus.CONFLICT, "상품 상세정보가 변경되었습니다. 최신 정보를 확인해 주세요."),
    DUPLICATE_REVIEW(HttpStatus.CONFLICT, "이미 리뷰를 작성한 상품입니다."),
    PRODUCT_VERSION_CONFLICT(HttpStatus.CONFLICT, "상품이 변경되었습니다. 최신 정보를 확인해 주세요."),
    OUT_OF_STOCK(HttpStatus.CONFLICT, "재고가 부족합니다."),
    CONCURRENT_UPDATE(HttpStatus.CONFLICT, "정보가 변경되었습니다. 최신 상태를 확인해 주세요."),
    INVALID_PAYMENT(HttpStatus.CONFLICT, "결제 상태 또는 금액을 확인해 주세요."),
    INVALID_CLAIM(HttpStatus.CONFLICT, "현재 교환·반품 상태 또는 신청 수량으로 처리할 수 없습니다."),
    CLAIM_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 교환·반품 신청입니다."),
    CART_EMPTY(HttpStatus.CONFLICT, "선택한 상점의 장바구니에 상품이 없습니다."),
    INVALID_ORDER_STATUS(HttpStatus.CONFLICT, "현재 주문 상태에서는 처리할 수 없습니다."),
    INVALID_DELIVERY_STATUS(HttpStatus.CONFLICT, "배송전 → 배송중 → 배송완료 순서로만 변경할 수 있습니다."),
    DELIVERY_VERSION_CONFLICT(HttpStatus.CONFLICT, "배송 정보가 변경되었습니다. 최신 정보를 확인해 주세요."),
    ALREADY_WITHDRAWN(HttpStatus.CONFLICT, "탈퇴한 회원입니다."),
    PENDING_ORDERS_EXIST(HttpStatus.CONFLICT, "배송이 끝나지 않은 주문이 있어 처리할 수 없습니다."),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String message;
}
