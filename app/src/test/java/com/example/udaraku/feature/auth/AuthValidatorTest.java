package com.example.udaraku.feature.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.udaraku.core.model.SensitivityLevel;
import com.example.udaraku.core.model.UserProfile;

import org.junit.Test;

import java.util.Arrays;

public class AuthValidatorTest {

    @Test
    public void isValidEmail_acceptsStandardAndRejectsInvalid() {
        assertTrue(AuthValidator.isValidEmail("student@siswa.um.edu.my"));
        assertTrue(AuthValidator.isValidEmail("  user.name+tag@gmail.com  "));
        assertFalse(AuthValidator.isValidEmail(""));
        assertFalse(AuthValidator.isValidEmail(null));
        assertFalse(AuthValidator.isValidEmail("not-an-email"));
        assertFalse(AuthValidator.isValidEmail("missing@domain"));
    }

    @Test
    public void isValidPasswordAndName_enforceMinimumLengths() {
        assertFalse(AuthValidator.isValidPassword("12345"));
        assertTrue(AuthValidator.isValidPassword("123456"));
        assertFalse(AuthValidator.isValidPassword(null));

        assertFalse(AuthValidator.isValidDisplayName("A"));
        assertFalse(AuthValidator.isValidDisplayName("  "));
        assertTrue(AuthValidator.isValidDisplayName("Ali"));
    }

    @Test
    public void sha256Hex_isDeterministicAndDistinct() {
        String h1 = AuthValidator.sha256Hex("secret123");
        String h2 = AuthValidator.sha256Hex("secret123");
        String h3 = AuthValidator.sha256Hex("secret124");
        assertEquals(64, h1.length());
        assertEquals(h1, h2);
        assertNotEquals(h1, h3);
    }

    @Test
    public void buildPrivateProfile_setsThresholdAndDeduplicatesZones() {
        UserProfile profile = AuthValidator.buildPrivateProfile(
                "uid-1",
                "  Aina  ",
                SensitivityLevel.ASTHMA,
                Arrays.asList("FSKTM", "fsktm", "KK12"),
                1_700_000_000_000L
        );
        assertEquals("Aina", profile.getDisplayName());
        assertEquals(SensitivityLevel.ASTHMA.getId(), profile.getSensitivityLevelId());
        assertEquals(SensitivityLevel.ASTHMA.getRecommendedAqiThreshold(), profile.getAqiAlertThreshold());
        assertEquals(2, profile.getSavedZoneIds().size());
        assertTrue(profile.getSavedZoneIds().contains("FSKTM"));
        assertTrue(profile.getSavedZoneIds().contains("KK12"));
    }

    @Test
    public void isSiswaMail_acceptsUmDomainsAndRejectsOtherEmails() {
        assertTrue(AuthValidator.isSiswaMail("student@siswa.um.edu.my"));
        assertTrue(AuthValidator.isSiswaMail("  LECTURER@UM.EDU.MY  "));
        assertFalse(AuthValidator.isSiswaMail("user@gmail.com"));
        assertFalse(AuthValidator.isSiswaMail("fake@siswa.um.edu.my.evil.com"));
        assertFalse(AuthValidator.isSiswaMail("not-an-email"));
        assertFalse(AuthValidator.isSiswaMail(null));
    }
}
