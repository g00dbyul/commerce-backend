package commerce.price.controller

import commerce.api.model.PriceResponse
import commerce.api.validation.ValidProductId
import commerce.price.service.PriceService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

@RestController
class PriceController(private val service: PriceService) {
    @GetMapping(
        "/internal/v1/products/{productId}/price",
        produces = [MediaType.APPLICATION_JSON_VALUE, "application/*+json"],
    )
    fun price(@PathVariable @ValidProductId productId: String): PriceResponse =
        service.price(productId)
}
