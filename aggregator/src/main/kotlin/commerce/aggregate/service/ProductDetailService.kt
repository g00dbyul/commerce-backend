package commerce.aggregate.service

import commerce.aggregate.client.UpstreamClient
import commerce.aggregate.model.InventorySummary
import commerce.aggregate.model.PriceSummary
import commerce.aggregate.model.ProductDetail
import commerce.aggregate.model.ProductSummary
import commerce.aggregate.model.ReviewSummary
import commerce.aggregate.model.ReviewsStatus
import commerce.aggregate.model.UpstreamFailure
import commerce.aggregate.model.UpstreamFailure.Reason
import commerce.aggregate.model.UpstreamSuccess
import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.util.function.Tuples

@Service
class ProductDetailService(private val upstream: UpstreamClient) {
    fun detail(productId: String): Mono<ProductDetail> {
        val required = Mono.zip(upstream.product(productId), upstream.price(productId), upstream.inventory(productId))
            .map { results ->
                val product = results.t1
                val price = results.t2
                val inventory = results.t3

                if (product is UpstreamFailure && product.reason == Reason.PRODUCT_NOT_FOUND) {
                    throw ApiException(ApiErrorCode.PRODUCT_NOT_FOUND)
                }
                if (listOf(product, price, inventory).any { it is UpstreamFailure && it.reason == Reason.TIMEOUT }) {
                    throw ApiException(ApiErrorCode.UPSTREAM_TIMEOUT)
                }
                if (product !is UpstreamSuccess || price !is UpstreamSuccess || inventory !is UpstreamSuccess) {
                    throw ApiException(ApiErrorCode.UPSTREAM_ERROR)
                }
                Tuples.of(product.body, price.body, inventory.body)
            }

        return Mono.zip(required, upstream.reviews(productId)).map { results ->
            val product = results.t1.t1
            val price = results.t1.t2
            val inventory = results.t1.t3
            val reviews = results.t2

            ProductDetail(
                productId = productId,
                product = ProductSummary(product.name, product.description),
                price = PriceSummary(price.amount, price.currency),
                inventory = InventorySummary(inventory.availableQuantity),
                reviews = if (reviews is UpstreamSuccess) ReviewSummary(reviews.body.totalCount, reviews.body.items) else null,
                reviewsStatus = when (reviews) {
                    is UpstreamSuccess -> ReviewsStatus.AVAILABLE
                    is UpstreamFailure -> if (reviews.reason == Reason.TIMEOUT) ReviewsStatus.TIMEOUT else ReviewsStatus.UNAVAILABLE
                },
            )
        }
    }
}
