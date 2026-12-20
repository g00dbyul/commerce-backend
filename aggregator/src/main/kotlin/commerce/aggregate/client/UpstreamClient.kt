package commerce.aggregate.client

import commerce.aggregate.config.UpstreamEndpoint
import commerce.aggregate.config.UpstreamProperties
import commerce.aggregate.model.UpstreamFailure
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
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono
import java.time.Instant
import java.util.concurrent.TimeoutException

@Component
class UpstreamClient(builder: WebClient.Builder, private val properties: UpstreamProperties) {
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
        )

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
            when (response.statusCode()) {
                HttpStatus.OK -> response.bodyToMono(type).map { body ->
                    if (body.productId == productId && isValid(body)) {
                        UpstreamSuccess(body)
                    } else {
                        UpstreamFailure.UNAVAILABLE
                    }
                }

                HttpStatus.NOT_FOUND -> {
                    if (allowProductNotFound) {
                        response.bodyToMono(ApiError::class.java).map { error ->
                            if (error.code == ApiErrorCode.PRODUCT_NOT_FOUND.name) {
                                UpstreamFailure.PRODUCT_NOT_FOUND
                            } else {
                                UpstreamFailure.UNAVAILABLE
                            }
                        }
                    } else {
                        Mono.just(UpstreamFailure.UNAVAILABLE)
                    }
                }

                HttpStatus.GATEWAY_TIMEOUT -> Mono.just(UpstreamFailure.TIMEOUT)
                else -> Mono.just(UpstreamFailure.UNAVAILABLE)
            }
        }
        .switchIfEmpty(Mono.just(UpstreamFailure.UNAVAILABLE))
        .timeout(endpoint.timeout)
        .onErrorResume(TimeoutException::class.java) { Mono.just(UpstreamFailure.TIMEOUT) }
        .onErrorResume { error ->
            logger.debug("Could not read upstream response for {}", path, error)
            Mono.just(UpstreamFailure.UNAVAILABLE)
        }

    private fun isValidReviews(response: ReviewsResponse): Boolean {
        if (response.totalCount < 0 || response.items.size.toLong() != minOf(response.totalCount, 5)) return false

        val order = response.items.map { review ->
            if (!isValidId(review.reviewId) || review.rating !in 1..5 || !review.createdAt.endsWith('Z')) return false
            Instant.parse(review.createdAt) to review.reviewId.toLong()
        }
        return order == order.sortedWith(compareByDescending<Pair<Instant, Long>> { it.first }.thenByDescending { it.second })
    }
}
