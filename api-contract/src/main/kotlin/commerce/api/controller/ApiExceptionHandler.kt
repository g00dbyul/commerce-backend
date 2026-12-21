package commerce.api.controller

import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import commerce.api.model.ApiError
import commerce.api.validation.ValidProductId
import org.apache.commons.logging.LogFactory
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.ErrorResponseException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException

@RestControllerAdvice
class ApiExceptionHandler {
    private val logger = LogFactory.getLog(javaClass)

    @ExceptionHandler(ApiException::class)
    fun handleApiException(error: ApiException): ResponseEntity<ApiError> = response(error.errorCode)

    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleMethodValidation(error: HandlerMethodValidationException): ResponseEntity<ApiError> {
        val invalidProductId = !error.isForReturnValue && error.parameterValidationResults.any {
            it.methodParameter.hasParameterAnnotation(ValidProductId::class.java)
        }
        return if (invalidProductId) response(ApiErrorCode.INVALID_PRODUCT_ID) else handleFrameworkError(error)
    }

    @ExceptionHandler(ErrorResponseException::class)
    fun handleFrameworkError(error: ErrorResponseException): ResponseEntity<ApiError> {
        val status = error.statusCode
        val body = when {
            status == HttpStatus.NOT_FOUND -> ApiErrorCode.ROUTE_NOT_FOUND.toBody()
            status == HttpStatus.METHOD_NOT_ALLOWED -> ApiErrorCode.METHOD_NOT_ALLOWED.toBody()
            status.is5xxServerError -> {
                logger.error("Framework error while handling an API request", error)
                ApiErrorCode.INTERNAL_ERROR.toBody()
            }
            else -> ApiError("HTTP_${status.value()}", "요청을 처리할 수 없습니다.")
        }
        return ResponseEntity.status(status)
            .headers(error.headers)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpectedError(error: Exception): ResponseEntity<ApiError> {
        logger.error("Unexpected error while handling an API request", error)
        return response(ApiErrorCode.INTERNAL_ERROR)
    }

    private fun response(code: ApiErrorCode): ResponseEntity<ApiError> =
        ResponseEntity.status(code.status).body(code.toBody())

    private fun ApiErrorCode.toBody(): ApiError = ApiError(name, message)
}
