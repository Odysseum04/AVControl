package com.odysseum04.avcontrol

import com.odysseum04.avcontrol.ui.screens.License
import com.odysseum04.avcontrol.ui.screens.toParagraphs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LicensesTest {
    @Test fun everyLicenceShipsItsFullText() {
        License.entries.forEach {
            val text = File("src/main/assets/licenses/${it.file}").readText()
            assertTrue(it.file, text.length > 4000 && text.toParagraphs().size > 10)
        }
    }

    @Test fun hardWrappedLinesAreJoined() {
        assertEquals(
            listOf("Title", "one two", "three"),
            "Title\n-----\n\n  one\n  two\r\n\r\n   \n\nthree\n".toParagraphs(),
        )
    }
}
