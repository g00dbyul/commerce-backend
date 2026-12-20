package commerce.api.model

interface ProductScopedResponse {
    val productId: String
}

data class ProductResponse(
    override val productId: String,
    val name: String,
    val description: String,
) : ProductScopedResponse

data class PriceResponse(
    override val productId: String,
    val amount: Long,
    val currency: String,
) : ProductScopedResponse

data class InventoryResponse(
    override val productId: String,
    val availableQuantity: Long,
) : ProductScopedResponse

data class ReviewsResponse(
    override val productId: String,
    val totalCount: Long,
    val items: List<Review>,
) : ProductScopedResponse

data class Review(
    val reviewId: String,
    val rating: Int,
    val content: String,
    val createdAt: String,
)
