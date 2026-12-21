package commerce.aggregate.controller

import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.reactive.server.WebTestClient
import reactor.core.publisher.Mono
import reactor.netty.http.server.HttpServer
import reactor.netty.http.server.HttpServerResponse

@SpringBootTest
@AutoConfigureWebTestClient
class UpstreamJsonDecodingTest @Autowired constructor(private val client: WebTestClient) {
    @Test
    fun `valid price JSON is decoded through the configured WebClient`() {
        client.get().uri(DETAIL, "1001").exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.productId").isEqualTo("1001")
            .jsonPath("$.price.amount").isEqualTo(19900)
    }

    @Test
    fun `rejects a numeric upstream product ID even when its value matches the request`() {
        expectUpstreamError("1002")
    }

    @Test
    fun `rejects an upstream price with no amount`() {
        expectUpstreamError("1003")
    }

    private fun expectUpstreamError(productId: String) {
        client.get().uri(DETAIL, productId).exchange()
            .expectStatus().isEqualTo(HttpStatus.BAD_GATEWAY)
            .expectBody().jsonPath("$.code").isEqualTo("UPSTREAM_ERROR")
    }

    companion object {
        private const val DETAIL = "/api/v1/products/{productId}/detail"
        private const val INTERNAL = "/internal/v1/products/{productId}"

        private val upstream by lazy {
            HttpServer.create().host("127.0.0.1").port(0)
                .route { routes ->
                    routes.get(INTERNAL) { request, response ->
                        response.json("""{"productId":"${request.param("productId")}","name":"Shirt","description":"Cotton"}""")
                    }
                    routes.get("$INTERNAL/price") { request, response ->
                        val productId = request.param("productId")
                        val body = when (productId) {
                            "1002" -> """{"productId":1002,"amount":19900,"currency":"KRW"}"""
                            "1003" -> """{"productId":"1003","currency":"KRW"}"""
                            else -> """{"productId":"$productId","amount":19900,"currency":"KRW"}"""
                        }
                        response.json(body)
                    }
                    routes.get("$INTERNAL/inventory") { request, response ->
                        response.json("""{"productId":"${request.param("productId")}","availableQuantity":12}""")
                    }
                    routes.get("$INTERNAL/reviews") { request, response ->
                        response.json("""{"productId":"${request.param("productId")}","totalCount":0,"items":[]}""")
                    }
                }
                .bindNow()
        }

        @JvmStatic
        @DynamicPropertySource
        fun upstreamProperties(registry: DynamicPropertyRegistry) {
            val url = "http://127.0.0.1:${upstream.port()}"
            for (api in listOf("product", "price", "inventory", "reviews")) {
                registry.add("commerce.upstreams.$api.base-url") { url }
                registry.add("commerce.upstreams.$api.timeout") { "3s" }
            }
        }

        @JvmStatic
        @AfterAll
        fun stopUpstream() {
            upstream.disposeNow()
        }

        private fun HttpServerResponse.json(body: String) =
            header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE).sendString(Mono.just(body))
    }
}
