package commerce.aggregate.service

import commerce.aggregate.client.UpstreamClient
import commerce.aggregate.model.InventorySummary
import commerce.aggregate.model.PriceSummary
import commerce.aggregate.model.ProductDetail
import commerce.aggregate.model.ProductSummary
import commerce.aggregate.model.ReviewSummary
import commerce.aggregate.model.ReviewsStatus
import commerce.aggregate.model.UpstreamFailure
import commerce.aggregate.model.UpstreamSuccess
import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono

@Service
class ProductDetailService(private val upstream: UpstreamClient) {
    fun detail(productId: String): Mono<ProductDetail> = Mono.zip(
        upstream.product(productId),
        upstream.price(productId),
        upstream.inventory(productId),
        upstream.reviews(productId),
    ).map { results ->
        val product = results.t1
        val price = results.t2
        val inventory = results.t3
        val reviews = results.t4

        // Keep each result until the required endpoints can be evaluated in priority order.
        if (product == UpstreamFailure.PRODUCT_NOT_FOUND) throw ApiException(ApiErrorCode.PRODUCT_NOT_FOUND)
        if (UpstreamFailure.TIMEOUT in listOf(product, price, inventory)) throw ApiException(ApiErrorCode.UPSTREAM_TIMEOUT)
        if (product !is UpstreamSuccess || price !is UpstreamSuccess || inventory !is UpstreamSuccess) {
            throw ApiException(ApiErrorCode.UPSTREAM_ERROR)
        }

        ProductDetail(
            productId = productId,
            product = ProductSummary(product.body.name, product.body.description),
            price = PriceSummary(price.body.amount, price.body.currency),
            inventory = InventorySummary(inventory.body.availableQuantity),
            reviews = if (reviews is UpstreamSuccess) ReviewSummary(reviews.body.totalCount, reviews.body.items) else null,
            reviewsStatus = when (reviews) {
                is UpstreamSuccess -> ReviewsStatus.AVAILABLE
                UpstreamFailure.TIMEOUT -> ReviewsStatus.TIMEOUT
                else -> ReviewsStatus.UNAVAILABLE
            },
        )
    }
}
