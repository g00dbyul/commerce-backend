package commerce.product

import commerce.api.controller.ApiExceptionHandler
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Import

@SpringBootApplication
@Import(ApiExceptionHandler::class)
class ProductApplication

fun main(args: Array<String>) {
    runApplication<ProductApplication>(*args)
}
