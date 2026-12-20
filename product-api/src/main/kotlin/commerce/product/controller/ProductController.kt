package commerce.product.controller

import commerce.api.model.ProductResponse
import commerce.api.validation.ValidProductId
import commerce.product.service.ProductService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
class ProductController(private val service: ProductService) {
    @GetMapping("/internal/v1/products/{productId}")
    fun product(@PathVariable @ValidProductId productId: String): Mono<ProductResponse> =
        service.product(productId)
}
