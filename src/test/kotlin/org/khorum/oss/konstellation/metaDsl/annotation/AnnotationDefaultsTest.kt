package org.khorum.oss.konstellation.metaDsl.annotation

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.khorum.oss.konstellation.metaDsl.annotation.defaults.DefaultEnum
import org.khorum.oss.konstellation.metaDsl.annotation.defaults.DefaultValue
import org.khorum.oss.konstellation.metaDsl.annotation.defaults.state.DefaultState
import org.khorum.oss.konstellation.metaDsl.annotation.defaults.state.standard.DefaultFalse
import org.khorum.oss.konstellation.metaDsl.annotation.defaults.state.standard.DefaultTrue
import org.khorum.oss.konstellation.metaDsl.annotation.defaults.state.standard.NegationFunctionTemplate
import org.khorum.oss.konstellation.metaDsl.annotation.defaults.state.standard.ValidFunctionTemplate
import kotlin.reflect.KClass
import kotlin.reflect.KParameter
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Regression tests for annotation default parameter values.
 * Prevents accidental changes to defaults that would break consumers.
 *
 * The annotations use SOURCE retention, so they never appear on runtime elements, but their
 * classes are still compiled with their defaults. Calling an annotation's constructor through
 * Kotlin reflection with only the required arguments creates an instance that carries the
 * compiled defaults, and each test reads the actual value from it.
 */
class AnnotationDefaultsTest {

    /**
     * Helper: asserts that [paramName] is optional and that its compiled default equals
     * [expectedDefault]. [requiredArgs] supplies values for the annotation's required parameters,
     * so an instance can be built from the defaults alone.
     */
    private fun <T : Annotation> assertDefault(
        annotationClass: KClass<T>,
        paramName: String,
        expectedDefault: Any?,
        requiredArgs: Map<String, Any> = emptyMap()
    ) {
        val constructor = annotationClass.primaryConstructor
            ?: error("No primary constructor for ${annotationClass.simpleName}")
        val param = constructor.parameters.find { it.name == paramName }
            ?: error("No parameter '$paramName' in ${annotationClass.simpleName}")

        assertTrue(
            param.isOptional,
            "Parameter '$paramName' in ${annotationClass.simpleName} should have a default value"
        )

        val args = requiredArgs.mapKeys { (name, _) ->
            constructor.parameters.find { it.name == name }
                ?: error("No parameter '$name' in ${annotationClass.simpleName}")
        }
        val instance = constructor.callBy(args)
        val actual = annotationClass.memberProperties.first { it.name == paramName }.get(instance)

        assertEquals(
            expectedDefault, actual,
            "Default of '$paramName' in ${annotationClass.simpleName}"
        )
    }

    /**
     * Helper: asserts a parameter exists and is required (no default).
     */
    private fun <T : Annotation> assertRequired(annotationClass: KClass<T>, paramName: String) {
        val constructor = annotationClass.primaryConstructor
            ?: error("No primary constructor for ${annotationClass.simpleName}")
        val param = constructor.parameters.find { it.name == paramName }
            ?: error("No parameter '$paramName' in ${annotationClass.simpleName}")

        assertEquals(
            false, param.isOptional,
            "Parameter '$paramName' in ${annotationClass.simpleName} should be required (no default)"
        )
    }

    /**
     * Helper: verifies the exact parameter names and count for an annotation.
     */
    private fun <T : Annotation> assertParameterNames(
        annotationClass: KClass<T>,
        expectedNames: List<String>
    ) {
        val constructor = annotationClass.primaryConstructor
            ?: error("No primary constructor for ${annotationClass.simpleName}")
        val actualNames = constructor.parameters
            .filter { it.kind == KParameter.Kind.VALUE }
            .map { it.name }
        assertEquals(
            expectedNames, actualNames,
            "Parameter names mismatch in ${annotationClass.simpleName}"
        )
    }

    @Nested
    inner class GeneratedDslAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(
                GeneratedDsl::class,
                listOf("name", "debug")
            )
        }

        @Test
        fun `name has a default`() {
            assertDefault(GeneratedDsl::class, "name", "")
        }

        @Test
        fun `debug has a default`() {
            assertDefault(GeneratedDsl::class, "debug", false)
        }
    }

    @Nested
    inner class PublicDslPropertyAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(PublicDslProperty::class, listOf("restrictSetter", "wrapInFunction"))
        }

        @Test
        fun `restrictSetter has a default`() {
            assertDefault(PublicDslProperty::class, "restrictSetter", false)
        }

        @Test
        fun `wrapInFunction has a default`() {
            assertDefault(PublicDslProperty::class, "wrapInFunction", false)
        }
    }

    @Nested
    inner class PrivateDslPropertyAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(PrivateDslProperty::class, listOf("restrictSetter", "wrapInFunction"))
        }

        // The README and IMPLEMENTATION_GUIDE document false here, but the annotation (and the
        // published 1.0.16) defaults to true. This pins what consumers get today.
        @Test
        fun `restrictSetter has a default`() {
            assertDefault(PrivateDslProperty::class, "restrictSetter", true)
        }

        @Test
        fun `wrapInFunction has a default`() {
            assertDefault(PrivateDslProperty::class, "wrapInFunction", true)
        }
    }

    @Nested
    inner class DefaultEnumAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(DefaultEnum::class, listOf("value", "packageName", "className"))
        }

        @Test
        fun `value is required`() {
            assertRequired(DefaultEnum::class, "value")
        }

        @Test
        fun `packageName has a default`() {
            assertDefault(DefaultEnum::class, "packageName", "", mapOf("value" to "A"))
        }

        @Test
        fun `className has a default`() {
            assertDefault(DefaultEnum::class, "className", "", mapOf("value" to "A"))
        }
    }

    @Nested
    inner class DefaultValueAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(DefaultValue::class, listOf("value", "packageName", "className", "inferType"))
        }

        @Test
        fun `value is required`() {
            assertRequired(DefaultValue::class, "value")
        }

        @Test
        fun `packageName has a default`() {
            assertDefault(DefaultValue::class, "packageName", "", mapOf("value" to "1"))
        }

        @Test
        fun `className has a default`() {
            assertDefault(DefaultValue::class, "className", "", mapOf("value" to "1"))
        }

        @Test
        fun `inferType has a default`() {
            assertDefault(DefaultValue::class, "inferType", true, mapOf("value" to "1"))
        }
    }

    @Nested
    inner class ListDslAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(
                ListDsl::class,
                listOf("minSize", "maxSize", "uniqueElements", "sorted", "withVararg", "withProvider")
            )
        }

        @Test
        fun `minSize has a default`() {
            assertDefault(ListDsl::class, "minSize", -1)
        }

        @Test
        fun `maxSize has a default`() {
            assertDefault(ListDsl::class, "maxSize", -1)
        }

        @Test
        fun `uniqueElements has a default`() {
            assertDefault(ListDsl::class, "uniqueElements", false)
        }

        @Test
        fun `sorted has a default`() {
            assertDefault(ListDsl::class, "sorted", false)
        }

        @Test
        fun `withVararg has a default`() {
            assertDefault(ListDsl::class, "withVararg", true)
        }

        @Test
        fun `withProvider has a default`() {
            assertDefault(ListDsl::class, "withProvider", true)
        }
    }

    @Nested
    inner class MapDslAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(MapDsl::class, listOf("minSize", "maxSize", "withVararg", "withProvider"))
        }

        @Test
        fun `minSize has a default`() {
            assertDefault(MapDsl::class, "minSize", -1)
        }

        @Test
        fun `maxSize has a default`() {
            assertDefault(MapDsl::class, "maxSize", -1)
        }

        @Test
        fun `withVararg has a default`() {
            assertDefault(MapDsl::class, "withVararg", true)
        }

        @Test
        fun `withProvider has a default`() {
            assertDefault(MapDsl::class, "withProvider", true)
        }
    }

    @Nested
    inner class DeprecatedDslAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(DeprecatedDsl::class, listOf("message", "replaceWith"))
        }

        @Test
        fun `message is required`() {
            assertRequired(DeprecatedDsl::class, "message")
        }

        @Test
        fun `replaceWith has a default`() {
            assertDefault(DeprecatedDsl::class, "replaceWith", "", mapOf("message" to "old"))
        }
    }

    @Nested
    inner class DescriptionAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(DslDescription::class, listOf("value"))
        }

        @Test
        fun `value is required`() {
            assertRequired(DslDescription::class, "value")
        }
    }

    @Nested
    inner class AliasAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(DslAlias::class, listOf("names"))
        }

        @Test
        fun `names is required`() {
            assertRequired(DslAlias::class, "names")
        }
    }

    @Nested
    inner class RootDslAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(RootDsl::class, listOf("name", "alias"))
        }

        @Test
        fun `name has a default`() {
            assertDefault(RootDsl::class, "name", "")
        }

        @Test
        fun `alias has a default`() {
            assertDefault(RootDsl::class, "alias", "")
        }
    }

    @Nested
    inner class TransientDslAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(TransientDsl::class, listOf("reason"))
        }

        @Test
        fun `reason has a default`() {
            assertDefault(TransientDsl::class, "reason", "")
        }
    }

    @Nested
    inner class InjectDslMethodAnnotation {
        @Test
        fun `has no parameters`() {
            assertParameterNames(InjectDslMethod::class, emptyList())
        }
    }

    @Nested
    inner class DefaultStateAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(DefaultState::class, listOf("type"))
        }

        @Test
        fun `type is required`() {
            assertRequired(DefaultState::class, "type")
        }
    }

    @Nested
    inner class DefaultFalseAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(DefaultFalse::class, listOf("validFunctionName", "validTemplate", "negationFunctionName", "negationTemplate"))
        }

        @Test
        fun `has expected defaults`() {
            assertDefault(DefaultFalse::class, "validFunctionName", "")
            assertDefault(DefaultFalse::class, "validTemplate", ValidFunctionTemplate.SELF)
            assertDefault(DefaultFalse::class, "negationFunctionName", "")
            assertDefault(DefaultFalse::class, "negationTemplate", NegationFunctionTemplate.NOT)
        }
    }

    @Nested
    inner class DefaultTrueAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(DefaultTrue::class, listOf("negationFunctionName", "negationTemplate", "validFunctionName", "validTemplate"))
        }

        @Test
        fun `has expected defaults`() {
            assertDefault(DefaultTrue::class, "negationFunctionName", "")
            assertDefault(DefaultTrue::class, "negationTemplate", NegationFunctionTemplate.NOT)
            assertDefault(DefaultTrue::class, "validFunctionName", "")
            assertDefault(DefaultTrue::class, "validTemplate", ValidFunctionTemplate.SELF)
        }
    }

    @Nested
    inner class ValidateDslAnnotation {
        @Test
        fun `has expected parameters`() {
            assertParameterNames(ValidateDsl::class, listOf("expression", "message"))
        }

        @Test
        fun `expression is required`() {
            assertRequired(ValidateDsl::class, "expression")
        }

        @Test
        fun `message has a default`() {
            assertDefault(ValidateDsl::class, "message", "", mapOf("expression" to "it > 0"))
        }
    }
}
