package `in`.testpress.course.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class DomainContentTest {

    @Test
    fun formatRemainingUnderOneDay_formatsHoursAndMinutesWithoutTruncating() {
        val twoHoursOneMin = TimeUnit.HOURS.toMillis(2) + TimeUnit.MINUTES.toMillis(1)
        val oneHourFiftyNineMin = TimeUnit.HOURS.toMillis(1) + TimeUnit.MINUTES.toMillis(59)
        val exactFromLogs = 1796032495000L - 1796025415121L // 117.998 minutes

        assertEquals("in 2h 1m", DomainContent.formatRemainingUnderOneDay(twoHoursOneMin))
        assertEquals("in 1h 59m", DomainContent.formatRemainingUnderOneDay(oneHourFiftyNineMin))
        assertEquals("in 1h 58m", DomainContent.formatRemainingUnderOneDay(exactFromLogs))
    }

    @Test
    fun formatRemainingUnderOneDay_handlesExactHoursMinutesAndSubMinute() {
        assertEquals(
            "in 1h",
            DomainContent.formatRemainingUnderOneDay(TimeUnit.HOURS.toMillis(1))
        )
        assertEquals(
            "in 2h",
            DomainContent.formatRemainingUnderOneDay(TimeUnit.HOURS.toMillis(2))
        )
        assertEquals(
            "in 45m",
            DomainContent.formatRemainingUnderOneDay(TimeUnit.MINUTES.toMillis(45))
        )
        assertEquals(
            "in less than a minute",
            DomainContent.formatRemainingUnderOneDay(TimeUnit.SECONDS.toMillis(20))
        )
    }

    @Test
    fun formatRemainingUnderOneDay_clampsJustBelowOneDayBoundary() {
        val justBelowOneDay = TimeUnit.DAYS.toMillis(1) - TimeUnit.SECONDS.toMillis(15)
        assertEquals("in 23h 59m", DomainContent.formatRemainingUnderOneDay(justBelowOneDay))
    }

    @Test
    fun formatRemainingUnderOneDay_returnsNullForPastOrAtLeastOneDay() {
        assertNull(DomainContent.formatRemainingUnderOneDay(0L))
        assertNull(DomainContent.formatRemainingUnderOneDay(-TimeUnit.MINUTES.toMillis(5)))
        assertNull(DomainContent.formatRemainingUnderOneDay(TimeUnit.DAYS.toMillis(1)))
    }
}
