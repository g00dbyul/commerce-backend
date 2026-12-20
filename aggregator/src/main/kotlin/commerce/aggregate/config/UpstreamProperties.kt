package commerce.aggregate.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("commerce.upstreams")
data class UpstreamProperties(
    val product: UpstreamEndpoint,
    val price: UpstreamEndpoint,
    val inventory: UpstreamEndpoint,
    val reviews: UpstreamEndpoint,
)

data class UpstreamEndpoint(val baseUrl: String, val timeout: Duration)
