package commerce.product.service

import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import commerce.api.model.ProductResponse
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import java.time.Duration

@Service
class ProductService {
    private val products = listOf(
        ProductResponse("1001", "면 반팔 티셔츠", "면 100% 소재의 기본 티셔츠"),
        ProductResponse("1002", "리넨 셔츠", "가벼운 리넨 셔츠"),
    ).associateBy(ProductResponse::productId)

    fun product(productId: String): Mono<ProductResponse> {
        val product = products[productId] ?: throw ApiException(ApiErrorCode.PRODUCT_NOT_FOUND)
        return Mono.just(product).delayElement(Duration.ofMillis(100))
    }
}
