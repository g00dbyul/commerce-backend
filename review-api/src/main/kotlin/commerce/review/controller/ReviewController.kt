package commerce.review.controller

import commerce.api.model.ReviewsResponse
import commerce.api.validation.ValidProductId
import commerce.review.service.ReviewService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
class ReviewController(private val service: ReviewService) {
    @GetMapping("/internal/v1/products/{productId}/reviews")
    fun reviews(@PathVariable @ValidProductId productId: String): Mono<ReviewsResponse> =
        service.reviews(productId)
}
