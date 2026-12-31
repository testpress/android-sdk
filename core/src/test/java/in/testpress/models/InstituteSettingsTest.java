package in.testpress.models;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class InstituteSettingsTest {

    @Test
    public void testConstructor_withNullBaseUrl() throws Exception {
        try {
            new InstituteSettings(null);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("BaseUrl must not be null or Empty.", e.getMessage());
        }
    }

    @Test
    public void testConstructor_withEmptyBaseUrl() throws Exception {
        try {
            new InstituteSettings("");
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("BaseUrl must not be null or Empty.", e.getMessage());
        }
    }

    @Test
    public void testIsFloatingWindowAllowedInstitute_dentalPulseAcademy() {
        InstituteSettings allowed = new InstituteSettings("https://dentalpulseacademy.testpress.in");
        assertTrue(allowed.isFloatingWindowAllowedInstitute());

        InstituteSettings other = new InstituteSettings("https://example.testpress.in");
        assertFalse(other.isFloatingWindowAllowedInstitute());
    }
}
