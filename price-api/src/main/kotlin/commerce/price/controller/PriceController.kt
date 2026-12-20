package commerce.price.controller

import commerce.api.model.PriceResponse
import commerce.api.validation.ValidProductId
import commerce.price.service.PriceService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
class PriceController(private val service: PriceService) {
    @GetMapping("/internal/v1/products/{productId}/price")
    fun price(@PathVariable @ValidProductId productId: String): Mono<PriceResponse> =
        service.price(productId)
}
