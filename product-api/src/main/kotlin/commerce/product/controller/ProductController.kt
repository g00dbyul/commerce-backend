package commerce.product.controller

import commerce.api.model.ProductResponse
import commerce.api.validation.ValidProductId
import commerce.product.service.ProductService
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

@RestController
class ProductController(private val service: ProductService) {
    @GetMapping(
        "/internal/v1/products/{productId}",
        produces = [MediaType.APPLICATION_JSON_VALUE, "application/*+json"],
    )
    fun product(@PathVariable @ValidProductId productId: String): ProductResponse =
        service.product(productId)
}
