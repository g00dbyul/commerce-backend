package commerce.price.service

import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import commerce.api.model.PriceResponse
import org.springframework.stereotype.Service

@Service
class PriceService {
    private val prices = listOf(
        PriceResponse("1001", 19_900, "KRW"),
        PriceResponse("1002", 39_900, "KRW"),
    ).associateBy(PriceResponse::productId)

    fun price(productId: String): PriceResponse {
        val price = prices[productId] ?: throw ApiException(ApiErrorCode.PRICE_NOT_FOUND)
        Thread.sleep(200)
        return price
    }
}
