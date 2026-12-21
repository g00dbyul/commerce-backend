package commerce.aggregate.client

import commerce.aggregate.config.UpstreamEndpoint
import commerce.aggregate.config.UpstreamProperties
import commerce.aggregate.model.UpstreamFailure
import commerce.aggregate.model.UpstreamFailure.Reason
import commerce.aggregate.model.UpstreamResult
import commerce.aggregate.model.UpstreamSuccess
import commerce.api.error.ApiErrorCode
import commerce.api.model.ApiError
import commerce.api.model.InventoryResponse
import commerce.api.model.PriceResponse
import commerce.api.model.ProductResponse
import commerce.api.model.ProductScopedResponse
import commerce.api.model.ReviewsResponse
import commerce.api.validation.isValidId
import io.micrometer.core.instrument.MeterRegistry
import org.slf4j.LoggerFactory
import org.springframework.core.codec.CodecException
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.UnsupportedMediaTypeException
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.concurrent.TimeoutException

@Component
class UpstreamClient(
    builder: WebClient.Builder,
    private val properties: UpstreamProperties,
    private val meterRegistry: MeterRegistry,
) {
    private val client = builder.build()
    private val logger = LoggerFactory.getLogger(javaClass)

    fun product(productId: String): Mono<UpstreamResult<ProductResponse>> =
        get(properties.product, "/internal/v1/products/{productId}", productId, ProductResponse::class.java,
            allowProductNotFound = true,
        )

    fun price(productId: String): Mono<UpstreamResult<PriceResponse>> =
        get(properties.price, "/internal/v1/products/{productId}/price", productId, PriceResponse::class.java) {
            it.amount >= 0 && it.currency == "KRW"
        }

    fun inventory(productId: String): Mono<UpstreamResult<InventoryResponse>> =
        get(properties.inventory, "/internal/v1/products/{productId}/inventory", productId, InventoryResponse::class.java) {
            it.availableQuantity >= 0
        }

    fun reviews(productId: String): Mono<UpstreamResult<ReviewsResponse>> =
        get(properties.reviews, "/internal/v1/products/{productId}/reviews", productId, ReviewsResponse::class.java,
            isValid = ::isValidReviews,
        ).doOnNext { result ->
            if (result is UpstreamFailure) {
                val reason = result.reason.name.lowercase()
                logger.warn("Upstream call failed api=reviews reason={} status={}", reason, result.httpStatus)
                meterRegistry.counter("commerce.upstream.failures", "api", "reviews", "reason", reason).increment()
            }
        }

    private fun <T : ProductScopedResponse> get(
        endpoint: UpstreamEndpoint,
        path: String,
        productId: String,
        type: Class<T>,
        allowProductNotFound: Boolean = false,
        isValid: (T) -> Boolean = { true },
    ): Mono<UpstreamResult<T>> = client.get()
        .uri(endpoint.baseUrl.trimEnd('/') + path, productId)
        .accept(MediaType.APPLICATION_JSON)
        .exchangeToMono<UpstreamResult<T>> { response ->
            val status = response.statusCode()
            when {
                status == HttpStatus.OK -> response.bodyToMono(type).map { body ->
                    if (body.productId == productId && isValid(body)) {
                        UpstreamSuccess(body)
                    } else {
                        UpstreamFailure(Reason.INVALID_RESPONSE, status.value())
                    }
                }

                status == HttpStatus.NOT_FOUND && allowProductNotFound -> response.bodyToMono(ApiError::class.java).map { error ->
                    if (error.code == ApiErrorCode.PRODUCT_NOT_FOUND.name) {
                        UpstreamFailure(Reason.PRODUCT_NOT_FOUND, status.value())
                    } else {
                        UpstreamFailure(Reason.UNEXPECTED_STATUS, status.value())
                    }
                }

                status == HttpStatus.GATEWAY_TIMEOUT -> Mono.just(UpstreamFailure(Reason.TIMEOUT, status.value()))
                else -> Mono.just(UpstreamFailure(Reason.UNEXPECTED_STATUS, status.value()))
            }
        }
        .switchIfEmpty(Mono.just(UpstreamFailure(Reason.INVALID_RESPONSE)))
        .timeout(endpoint.timeout)
        .onErrorResume(TimeoutException::class.java) { Mono.just(UpstreamFailure(Reason.TIMEOUT)) }
        .onErrorResume { error ->
            logger.debug("Could not read upstream response for {}", path, error)
            val reason = when (error) {
                is CodecException, is UnsupportedMediaTypeException -> Reason.INVALID_RESPONSE
                else -> Reason.REQUEST_FAILED
            }
            Mono.just(UpstreamFailure(reason))
        }

    private fun isValidReviews(response: ReviewsResponse): Boolean =
        response.totalCount >= 0 && response.items.size <= 5 && response.items.all { review ->
            isValidId(review.reviewId) && review.rating in 1..5 && isUtcInstant(review.createdAt)
        }

    private fun isUtcInstant(value: String): Boolean {
        if (!value.endsWith('Z')) return false
        return try {
            Instant.parse(value)
            true
        } catch (_: DateTimeParseException) {
            false
        }
    }
}
