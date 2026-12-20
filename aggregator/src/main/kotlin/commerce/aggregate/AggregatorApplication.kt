package commerce.aggregate

import commerce.aggregate.config.UpstreamProperties
import commerce.api.controller.ApiExceptionHandler
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Import

@SpringBootApplication
@EnableConfigurationProperties(UpstreamProperties::class)
@Import(ApiExceptionHandler::class)
class AggregatorApplication

fun main(args: Array<String>) {
    runApplication<AggregatorApplication>(*args)
}
