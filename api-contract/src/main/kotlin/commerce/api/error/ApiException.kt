package commerce.api.error

import org.springframework.http.HttpStatus

enum class ApiErrorCode(val status: HttpStatus, val message: String) {
    INVALID_PRODUCT_ID(HttpStatus.BAD_REQUEST, "상품 ID 형식이 올바르지 않습니다."),
    ROUTE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청 경로를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다."),
    PRICE_NOT_FOUND(HttpStatus.NOT_FOUND, "가격 정보를 찾을 수 없습니다."),
    INVENTORY_NOT_FOUND(HttpStatus.NOT_FOUND, "재고 정보를 찾을 수 없습니다."),
    UPSTREAM_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, "내부 API 응답 시간이 초과되었습니다."),
    UPSTREAM_ERROR(HttpStatus.BAD_GATEWAY, "내부 API 응답을 처리할 수 없습니다."),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "서비스를 일시적으로 이용할 수 없습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "요청을 처리하는 중 오류가 발생했습니다."),
}

class ApiException(val errorCode: ApiErrorCode) : RuntimeException(errorCode.message)
