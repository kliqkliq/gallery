package eu.kliq.gallery.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageProgressTrackerTest {
    @Test
    fun calculatesBoundedProgressForKnownContentLength() {
        assertEquals(0.5f, ImageProgress(50, 100).fraction)
        assertEquals(1f, ImageProgress(150, 100).fraction)
    }

    @Test
    fun unknownOrNonPositiveLengthHasNoDeterminateFraction() {
        assertNull(ImageProgress(25, null).fraction)
        assertNull(ImageProgress(25, 0).fraction)
    }
}
