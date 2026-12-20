package commerce.api.validation

import jakarta.validation.Constraint
import jakarta.validation.Payload
import jakarta.validation.ReportAsSingleViolation
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.Pattern
import kotlin.reflect.KClass

private const val ID_PATTERN = "[1-9][0-9]{0,18}"
private val idPattern = Regex(ID_PATTERN)

fun isValidId(value: String): Boolean = idPattern.matches(value) && value.toLongOrNull() != null

@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [])
@Pattern(regexp = ID_PATTERN)
@DecimalMax("9223372036854775807")
@ReportAsSingleViolation
annotation class ValidProductId(
    val message: String = "상품 ID 형식이 올바르지 않습니다.",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)
