package commerce.review.config

import org.springframework.boot.context.properties.ConfigurationProperties

enum class ReviewMode { NORMAL, TIMEOUT, UNAVAILABLE }

@ConfigurationProperties("commerce.reviews")
data class ReviewProperties(val mode: ReviewMode)
