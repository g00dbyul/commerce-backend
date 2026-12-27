package commerce.review.controller

import commerce.api.model.ReviewsResponse
import commerce.api.validation.ValidProductId
import commerce.review.service.ReviewService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

@RestController
class ReviewController(private val service: ReviewService) {
    @GetMapping(
        "/internal/v1/products/{productId}/reviews",
        produces = [MediaType.APPLICATION_JSON_VALUE, "application/*+json"],
    )
    fun reviews(@PathVariable @ValidProductId productId: String): ReviewsResponse =
        service.reviews(productId)
}
