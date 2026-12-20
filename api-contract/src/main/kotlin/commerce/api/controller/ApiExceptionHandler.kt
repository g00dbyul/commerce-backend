package commerce.api.controller

import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import commerce.api.model.ApiError
import commerce.api.validation.ValidProductId
import org.apache.commons.logging.LogFactory
import org.springframework.http.ResponseEntity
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
        if (error.parameterValidationResults.any { it.methodParameter.hasParameterAnnotation(ValidProductId::class.java) }) {
            return response(ApiErrorCode.INVALID_PRODUCT_ID)
        }
        throw error
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpectedError(error: Exception): ResponseEntity<ApiError> {
        logger.error("Unexpected error while handling an API request", error)
        return response(ApiErrorCode.INTERNAL_ERROR)
    }

    private fun response(code: ApiErrorCode): ResponseEntity<ApiError> =
        ResponseEntity.status(code.status).body(ApiError(code.name, code.message))
}
