package commerce.review.service

import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import commerce.api.model.Review
import commerce.api.model.ReviewsResponse
import commerce.review.config.ReviewMode
import commerce.review.config.ReviewProperties
import org.springframework.stereotype.Service

@Service
class ReviewService(private val properties: ReviewProperties) {
    private val reviewsByProduct = mapOf(
        "1001" to listOf(Review("501", 5, "사이즈가 잘 맞아요.", "2026-12-20T08:00:00Z")),
    )

    fun reviews(productId: String): ReviewsResponse {
        val delay = when (properties.mode) {
            ReviewMode.NORMAL -> 1_000L
            ReviewMode.TIMEOUT -> 2_000L
            ReviewMode.UNAVAILABLE -> throw ApiException(ApiErrorCode.SERVICE_UNAVAILABLE)
        }
        val reviews = reviewsByProduct[productId].orEmpty()
        Thread.sleep(delay)
        return ReviewsResponse(productId, reviews.size.toLong(), reviews.take(5))
    }
}
