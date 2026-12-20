package commerce.review.service

import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import commerce.api.model.Review
import commerce.api.model.ReviewsResponse
import commerce.review.config.ReviewMode
import commerce.review.config.ReviewProperties
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import java.time.Duration

@Service
class ReviewService(private val properties: ReviewProperties) {
    private val reviewsByProduct = mapOf(
        "1001" to listOf(Review("501", 5, "사이즈가 잘 맞아요.", "2026-12-20T08:00:00Z")),
    )

    fun reviews(productId: String): Mono<ReviewsResponse> {
        val delay = when (properties.mode) {
            ReviewMode.NORMAL -> Duration.ofSeconds(1)
            ReviewMode.TIMEOUT -> Duration.ofSeconds(2)
            ReviewMode.UNAVAILABLE -> throw ApiException(ApiErrorCode.SERVICE_UNAVAILABLE)
        }
        val reviews = reviewsByProduct[productId].orEmpty()
        val response = ReviewsResponse(productId, reviews.size.toLong(), reviews.take(5))
        return Mono.just(response).delayElement(delay)
    }
}
