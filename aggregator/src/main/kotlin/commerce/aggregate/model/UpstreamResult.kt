package commerce.aggregate.model

sealed interface UpstreamResult<out T>

data class UpstreamSuccess<T>(val body: T) : UpstreamResult<T>

enum class UpstreamFailure : UpstreamResult<Nothing> {
    PRODUCT_NOT_FOUND, TIMEOUT, UNAVAILABLE,
}
