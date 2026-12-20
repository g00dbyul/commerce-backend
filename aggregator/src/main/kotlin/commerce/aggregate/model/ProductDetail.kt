package commerce.aggregate.model

import commerce.api.model.Review

data class ProductDetail(
    val productId: String,
    val product: ProductSummary,
    val price: PriceSummary,
    val inventory: InventorySummary,
    val reviews: ReviewSummary?,
    val reviewsStatus: ReviewsStatus,
)

data class ProductSummary(val name: String, val description: String)
data class PriceSummary(val amount: Long, val currency: String)
data class InventorySummary(val availableQuantity: Long)
data class ReviewSummary(val totalCount: Long, val items: List<Review>)

enum class ReviewsStatus { AVAILABLE, TIMEOUT, UNAVAILABLE }
