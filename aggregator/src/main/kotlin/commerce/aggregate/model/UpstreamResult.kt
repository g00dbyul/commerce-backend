package commerce.aggregate.model

sealed interface UpstreamResult<out T>

data class UpstreamSuccess<T>(val body: T) : UpstreamResult<T>

data class UpstreamFailure(val reason: Reason, val httpStatus: Int? = null) : UpstreamResult<Nothing> {
    enum class Reason {
        PRODUCT_NOT_FOUND, TIMEOUT, INVALID_RESPONSE, UNEXPECTED_STATUS, REQUEST_FAILED,
    }
}
