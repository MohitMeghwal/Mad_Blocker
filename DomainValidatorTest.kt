package com.madblocker

import com.madblocker.utils.DomainValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainValidatorTest {
    @Test
    fun normalizeStripsProtocolAndPath() {
        assertEquals("ads.example.com", DomainValidator.normalize("https://Ads.Example.com/banner?x=1"))
        assertEquals("tracker.net", DomainValidator.normalize("  *.tracker.net.  "))
    }

    @Test
    fun validatesHostnames() {
        assertTrue(DomainValidator.isValid("ads.example.com"))
        assertTrue(DomainValidator.isValid("doubleclick.net"))
        assertFalse(DomainValidator.isValid("not a domain"))
        assertFalse(DomainValidator.isValid("localhost"))
        assertFalse(DomainValidator.isValid(""))
    }

    @Test
    fun matchesSubdomainsSafely() {
        assertTrue(DomainValidator.matchesDomainOrSubdomain("a.b.doubleclick.net", "doubleclick.net"))
        assertTrue(DomainValidator.matchesDomainOrSubdomain("doubleclick.net", "doubleclick.net"))
        assertFalse(DomainValidator.matchesDomainOrSubdomain("notdoubleclick.net", "doubleclick.net"))
    }
}
