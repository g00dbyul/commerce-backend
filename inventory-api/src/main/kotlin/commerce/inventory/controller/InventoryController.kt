package commerce.inventory.controller

import commerce.api.model.InventoryResponse
import commerce.api.validation.ValidProductId
import commerce.inventory.service.InventoryService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
class InventoryController(private val service: InventoryService) {
    @GetMapping("/internal/v1/products/{productId}/inventory")
    fun inventory(@PathVariable @ValidProductId productId: String): Mono<InventoryResponse> =
        service.inventory(productId)
}
