package commerce.aggregate.controller

import commerce.aggregate.model.ProductDetail
import commerce.aggregate.service.ProductDetailService
import commerce.api.validation.ValidProductId
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono

@RestController
class ProductDetailController(private val service: ProductDetailService) {
    @GetMapping("/api/v1/products/{productId}/detail")
    fun detail(@PathVariable @ValidProductId productId: String): Mono<ProductDetail> =
        service.detail(productId)
}
