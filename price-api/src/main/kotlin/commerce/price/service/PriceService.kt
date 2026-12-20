package commerce.price.service

import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import commerce.api.model.PriceResponse
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import java.time.Duration

@Service
class PriceService {
    private val prices = listOf(
        PriceResponse("1001", 19_900, "KRW"),
        PriceResponse("1002", 39_900, "KRW"),
    ).associateBy(PriceResponse::productId)

    fun price(productId: String): Mono<PriceResponse> {
        val price = prices[productId] ?: throw ApiException(ApiErrorCode.PRICE_NOT_FOUND)
        return Mono.just(price).delayElement(Duration.ofMillis(200))
    }
}
