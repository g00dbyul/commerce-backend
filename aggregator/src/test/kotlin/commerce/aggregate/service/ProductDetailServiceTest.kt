package commerce.aggregate.service

import commerce.aggregate.client.UpstreamClient
import commerce.aggregate.config.UpstreamEndpoint
import commerce.aggregate.config.UpstreamProperties
import commerce.aggregate.model.ReviewsStatus
import commerce.api.error.ApiErrorCode
import commerce.api.error.ApiException
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.client.ClientResponse
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono
import reactor.test.StepVerifier
import reactor.test.publisher.PublisherProbe
import java.time.Duration

class ProductDetailServiceTest {
    @Test
    fun `product not found takes priority over a timeout and cancels the review`() {
        val reviews = PublisherProbe.of(Mono.never<ClientResponse>())
        val detail = service(
            product = Mono.defer { Mono.delay(Duration.ofMillis(100)) }.thenReturn(
                jsonResponse(HttpStatus.NOT_FOUND, """{"code":"PRODUCT_NOT_FOUND","message":"missing"}"""),
            ),
            price = Mono.just(ClientResponse.create(HttpStatus.GATEWAY_TIMEOUT).build()),
            reviews = reviews.mono(),
        )

        StepVerifier.withVirtualTime { detail.detail("1001") }
            .expectSubscription()
            .then { reviews.assertWasSubscribed() }
            .thenAwait(Duration.ofMillis(100))
            .expectErrorSatisfies { error ->
                assertEquals(ApiErrorCode.PRODUCT_NOT_FOUND, assertInstanceOf(ApiException::class.java, error).errorCode)
            }
            .verify(Duration.ofSeconds(5))

        reviews.assertWasCancelled()
    }

    @Test
    fun `required timeout takes priority over an earlier required HTTP failure`() {
        val reviews = PublisherProbe.of(Mono.never<ClientResponse>())
        val detail = service(
            price = Mono.just(ClientResponse.create(HttpStatus.SERVICE_UNAVAILABLE).build()),
            inventory = Mono.never(),
            reviews = reviews.mono(),
        )

        StepVerifier.withVirtualTime { detail.detail("1001") }
            .expectSubscription()
            .expectNoEvent(Duration.ofMillis(499))
            .thenAwait(Duration.ofMillis(1))
            .expectErrorSatisfies { error ->
                assertEquals(ApiErrorCode.UPSTREAM_TIMEOUT, assertInstanceOf(ApiException::class.java, error).errorCode)
            }
            .verify(Duration.ofSeconds(5))

        reviews.assertWasCancelled()
    }

    @Test
    fun `price failure returns a bad gateway error and cancels the pending review`() {
        val reviews = PublisherProbe.of(Mono.never<ClientResponse>())
        val detail = service(
            price = Mono.defer { Mono.delay(Duration.ofMillis(200)) }
                .thenReturn(ClientResponse.create(HttpStatus.SERVICE_UNAVAILABLE).build()),
            reviews = reviews.mono(),
        )

        StepVerifier.withVirtualTime { detail.detail("1001") }
            .expectSubscription()
            .then { reviews.assertWasSubscribed() }
            .thenAwait(Duration.ofMillis(200))
            .expectErrorSatisfies { error ->
                assertEquals(ApiErrorCode.UPSTREAM_ERROR, assertInstanceOf(ApiException::class.java, error).errorCode)
            }
            .verify(Duration.ofSeconds(5))

        reviews.assertWasCancelled()
    }

    @Test
    fun `keeps required data and counts a review timeout`() {
        val meters = SimpleMeterRegistry()
        val detail = service(reviews = Mono.never(), meters = meters)

        StepVerifier.withVirtualTime { detail.detail("1001") }
            .expectSubscription()
            .expectNoEvent(Duration.ofMillis(1_499))
            .thenAwait(Duration.ofMillis(1))
            .assertNext { response ->
                assertEquals("1001", response.productId)
                assertEquals(ReviewsStatus.TIMEOUT, response.reviewsStatus)
                assertNull(response.reviews)
            }
            .expectComplete()
            .verify(Duration.ofSeconds(5))

        assertEquals(1.0, meters.get("commerce.upstream.failures").tags("api", "reviews", "reason", "timeout").counter().count())
    }

    private fun service(
        product: Mono<ClientResponse> = Mono.just(jsonResponse(HttpStatus.OK, PRODUCT)),
        price: Mono<ClientResponse> = Mono.just(jsonResponse(HttpStatus.OK, PRICE)),
        inventory: Mono<ClientResponse> = Mono.just(jsonResponse(HttpStatus.OK, INVENTORY)),
        reviews: Mono<ClientResponse>,
        meters: SimpleMeterRegistry = SimpleMeterRegistry(),
    ): ProductDetailService {
        val builder = WebClient.builder().exchangeFunction { request ->
            when (request.url().path.substringAfterLast('/')) {
                "1001" -> product
                "price" -> price
                "inventory" -> inventory
                "reviews" -> reviews
                else -> error("Unexpected request ${request.url()}")
            }
        }
        val required = UpstreamEndpoint("http://internal.test", Duration.ofMillis(500))
        val review = required.copy(timeout = Duration.ofMillis(1_500))
        return ProductDetailService(UpstreamClient(builder, UpstreamProperties(required, required, required, review), meters))
    }

    private companion object {
        const val PRODUCT = """{"productId":"1001","name":"Shirt","description":"Cotton"}"""
        const val PRICE = """{"productId":"1001","amount":19900,"currency":"KRW"}"""
        const val INVENTORY = """{"productId":"1001","availableQuantity":12}"""

        fun jsonResponse(status: HttpStatus, body: String): ClientResponse = ClientResponse.create(status)
            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .body(body)
            .build()
    }
}
