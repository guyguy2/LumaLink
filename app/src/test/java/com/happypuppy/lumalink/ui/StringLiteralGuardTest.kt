package com.happypuppy.lumalink.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StringLiteralGuardTest {

    @Test
    fun noUserFacingStringLiteralsInAppOrSharedUiSources() {
        val roots = listOf(
            File("src/main/java"),
            File("../shared/src/commonMain/kotlin/com/happypuppy/lumalink/ui"),
        )
        roots.forEach { root ->
            assertTrue("Missing ${root.absolutePath}", root.isDirectory)
        }

        val violations = roots.flatMap { root ->
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .flatMap { file -> findUserFacingLiterals(file.readText()).map { "${file.path}: $it" } }
                .toList()
        }

        assertEquals(
            "Move these to composeResources/values/strings.xml:\n" + violations.joinToString("\n"),
            emptyList<String>(),
            violations,
        )
    }

    @Test
    fun noColorGrayOrRawFontSizeSpOverridesOutsideUiTheme() {
        val roots = listOf(
            File("src/main/java/com/happypuppy/lumalink/ui"),
            File("../shared/src/commonMain/kotlin/com/happypuppy/lumalink/ui"),
        )
        roots.forEach { root ->
            assertTrue("Missing ${root.absolutePath}", root.isDirectory)
        }

        val forbidden = listOf(
            Regex("""\bColor\.(Gray|DarkGray|LightGray)\b"""),
            Regex("""\bfontSize\s*=\s*\d+(?:\.\d+)?\.sp\b"""),
        )
        val hits = roots.flatMap { root ->
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" && "/ui/theme/" !in it.path.replace('\\', '/') }
                .flatMap { file ->
                    val text = file.readText()
                    forbidden.flatMap { rx -> rx.findAll(text).map { "${file.path}: ${it.value}" } }
                }
                .toList()
        }

        assertEquals(
            "Use MaterialTheme color/typography tokens instead of raw literals:\n" + hits.joinToString("\n"),
            emptyList<String>(),
            hits,
        )
    }

    private companion object {
        const val LITERAL = "\"([^\"\\n]*[A-Za-z][^\"\\n]*)\""
        const val TEXT_SINK =
            """(?:\bText\(|\b(?:text|title|description|placeholder|message|actionLabel|onClickLabel|contentDescription|stateDescription|label|supportingText|hint)\s*=)"""
        val PATTERNS = listOf(
            Regex("""\bText\(\s*$LITERAL"""),
            Regex("""\b(?:text|title|description|placeholder|message|actionLabel|onClickLabel|contentDescription|stateDescription|label|supportingText|hint)\s*=\s*$LITERAL"""),
            Regex("""\bonClick\(\s*label\s*=\s*$LITERAL"""),
            Regex("""\bCustomAccessibilityAction\(\s*$LITERAL"""),
            Regex("""$TEXT_SINK\s*if\s*\([^"{}]{0,200}\)\s*$LITERAL"""),
            Regex("""$TEXT_SINK\s*if\b[^{}]{0,300}?\belse\s+$LITERAL"""),
        )

        fun findUserFacingLiterals(source: String): List<String> =
            PATTERNS.flatMap { pattern ->
                pattern.findAll(source).map { it.groups[1]!!.range.first to it.groupValues[1] }
            }
                .distinct()
                .sortedBy { it.first }
                .map { it.second }
    }
}
