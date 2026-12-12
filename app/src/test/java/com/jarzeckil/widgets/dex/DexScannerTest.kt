package com.jarzeckil.widgets.dex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Runs against a real DEX built by d8 from scripts/dex-fixture (see scripts/make-dex-fixture.sh). */
class DexScannerTest {
    private val dex: DexScanner by lazy {
        val stream = javaClass.getResourceAsStream("/dex/fixture.dex")
            ?: fail("Missing dex/fixture.dex: run scripts/make-dex-fixture.sh") as Nothing
        DexScanner(stream.use { it.readBytes() })
    }

    @Test
    fun findsEnumSiblingsAndRouterConstantsOfAnchor() {
        val found = dex.constStringsInMethodsUsing("BELL_MODE")
        assertTrue(found.containsAll(setOf("DEFAULT", "BELL_MODE", "DICTATION", "CAMERA_CAPTURE", "PROJECTS_LIST")))
    }

    @Test
    fun ignoresMethodsThatDoNotLoadAnchor() {
        assertFalse("UNRELATED_CONSTANT" in dex.constStringsInMethodsUsing("BELL_MODE"))
    }

    @Test
    fun returnsNothingForMissingAnchor() {
        assertEquals(emptySet<String>(), dex.constStringsInMethodsUsing("NOT_IN_THIS_DEX"))
    }

    @Test
    fun findsStringsByPrefix() {
        assertEquals(
            setOf("com.anthropic.claude.intent.extra.START_CHAT_MODE"),
            dex.stringsWithPrefix("com.anthropic.claude.intent."),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonDexBytes() {
        DexScanner(ByteArray(200))
    }
}
