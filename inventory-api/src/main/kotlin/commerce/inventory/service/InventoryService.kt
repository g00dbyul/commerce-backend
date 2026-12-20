package commerce.inventory.service

import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import commerce.api.model.InventoryResponse
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import java.time.Duration

@Service
class InventoryService {
    private val inventoryByProduct = listOf(
        InventoryResponse("1001", 12),
        InventoryResponse("1002", 0),
    ).associateBy(InventoryResponse::productId)

    fun inventory(productId: String): Mono<InventoryResponse> {
        val inventory = inventoryByProduct[productId] ?: throw ApiException(ApiErrorCode.INVENTORY_NOT_FOUND)
        return Mono.just(inventory).delayElement(Duration.ofMillis(150))
    }
}
