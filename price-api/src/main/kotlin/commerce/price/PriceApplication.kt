package commerce.price

import commerce.api.controller.ApiExceptionHandler
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Import

@SpringBootApplication
@Import(ApiExceptionHandler::class)
class PriceApplication

fun main(args: Array<String>) {
    runApplication<PriceApplication>(*args)
}
