package commerce.aggregate.controller

import io.micrometer.core.instrument.MeterRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.webclient.WebClientCustomizer
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.web.reactive.function.client.ClientResponse
import reactor.core.publisher.Mono

@SpringBootTest
@AutoConfigureWebTestClient
@Import(ProductDetailHttpTest.Upstreams::class)
@ExtendWith(OutputCaptureExtension::class)
class ProductDetailHttpTest @Autowired constructor(
    private val client: WebTestClient,
    private val reviews: StubReviews,
    private val meters: MeterRegistry,
) {
    @Test
    fun `unknown route uses the shared 404 body`() {
        client.get().uri("/nope").exchange()
            .expectStatus().isNotFound
            .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
            .expectBody().jsonPath("$.code").isEqualTo("ROUTE_NOT_FOUND")
    }

    @Test
    fun `wrong method preserves the Allow header and 405 status`() {
        client.post().uri(DETAIL).exchange()
            .expectStatus().isEqualTo(HttpStatus.METHOD_NOT_ALLOWED)
            .expectHeader().valueMatches(HttpHeaders.ALLOW, ".*\\bGET\\b.*")
            .expectBody().jsonPath("$.code").isEqualTo("METHOD_NOT_ALLOWED")
    }

    @Test
    fun `invalid product ID keeps the validation error`() {
        client.get().uri("/api/v1/products/01001/detail").exchange()
            .expectStatus().isBadRequest
            .expectBody().jsonPath("$.code").isEqualTo("INVALID_PRODUCT_ID")
    }

    @Test
    fun `passes through review count and list order from the review API`() {
        reviews.response = HttpStatus.OK to """
            {"productId":"1001","totalCount":3,"items":[
                {"reviewId":"501","rating":5,"content":"First","createdAt":"2026-12-20T08:00:00Z"},
                {"reviewId":"502","rating":4,"content":"Second","createdAt":"2026-12-21T08:00:00Z"}
            ]}
        """.trimIndent()

        client.get().uri(DETAIL).exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.reviewsStatus").isEqualTo("AVAILABLE")
            .jsonPath("$.reviews.totalCount").isEqualTo(3)
            .jsonPath("$.reviews.items[0].reviewId").isEqualTo("501")
            .jsonPath("$.reviews.items[1].reviewId").isEqualTo("502")
    }

    @Test
    fun `logs and counts a review 503 while the detail request succeeds`(output: CapturedOutput) {
        reviews.response = HttpStatus.SERVICE_UNAVAILABLE to ""
        val before = failures("unexpected_status")

        expectReviewsUnavailable()

        assertEquals(before + 1, failures("unexpected_status"))
        assertTrue(output.out.contains("api=reviews reason=unexpected_status status=503"))
    }

    @Test
    fun `counts an invalid review body separately from an HTTP failure`() {
        reviews.response = HttpStatus.OK to "{"
        val before = failures("invalid_response")

        expectReviewsUnavailable()

        assertEquals(before + 1, failures("invalid_response"))
    }

    private fun expectReviewsUnavailable() {
        client.get().uri(DETAIL).exchange()
            .expectStatus().isOk
            .expectBody().json("""{"reviews":null,"reviewsStatus":"UNAVAILABLE"}""")
    }

    private fun failures(reason: String): Double = meters.find("commerce.upstream.failures")
        .tags("api", "reviews", "reason", reason).counter()?.count() ?: 0.0

    @TestConfiguration(proxyBeanMethods = false)
    class Upstreams {
        @Bean
        fun stubReviews() = StubReviews()

        @Bean
        fun stubInternalApiCalls(reviews: StubReviews) = WebClientCustomizer { builder ->
            builder.exchangeFunction { request ->
                val (status, body) = when (request.url().path.substringAfterLast('/')) {
                    "1001" -> HttpStatus.OK to """{"productId":"1001","name":"Shirt","description":"Cotton"}"""
                    "price" -> HttpStatus.OK to """{"productId":"1001","amount":19900,"currency":"KRW"}"""
                    "inventory" -> HttpStatus.OK to """{"productId":"1001","availableQuantity":12}"""
                    "reviews" -> reviews.response
                    else -> error("Unexpected request ${request.url()}")
                }
                Mono.just(ClientResponse.create(status)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(body)
                    .build())
            }
        }
    }

    class StubReviews {
        @Volatile
        var response = HttpStatus.OK to """{"productId":"1001","totalCount":0,"items":[]}"""
    }

    private companion object {
        const val DETAIL = "/api/v1/products/1001/detail"
    }
}
