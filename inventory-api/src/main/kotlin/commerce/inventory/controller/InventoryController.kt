package commerce.inventory.controller

import commerce.api.model.InventoryResponse
import commerce.api.validation.ValidProductId
import commerce.inventory.service.InventoryService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

@RestController
class InventoryController(private val service: InventoryService) {
    @GetMapping(
        "/internal/v1/products/{productId}/inventory",
        produces = [MediaType.APPLICATION_JSON_VALUE, "application/*+json"],
    )
    fun inventory(@PathVariable @ValidProductId productId: String): InventoryResponse =
        service.inventory(productId)
}
