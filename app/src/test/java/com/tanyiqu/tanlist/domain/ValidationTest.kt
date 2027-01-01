package com.tanyiqu.tanlist.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationTest {

    @Test
    fun usernameRules() {
        assertEquals("abc_123", normalizeUsername("  ABC_123 "))
        assertNull(validateUsername("  User_01 "))
        assertNotNull(validateUsername("ab"))
        assertNotNull(validateUsername("has space"))
        assertNotNull(validateUsername("中文名"))
        assertNotNull(validateUsername("a".repeat(33)))
    }

    @Test
    fun passwordRules() {
        assertNull(validatePassword("12345678"))
        assertNull(validatePassword("a".repeat(72)))
        assertNotNull(validatePassword("1234567"))
        assertNotNull(validatePassword("a".repeat(73)))
    }

    @Test
    fun displayNameListAndTagRules() {
        assertNull(validateDisplayName("小明"))
        assertNotNull(validateDisplayName("   "))
        assertNotNull(validateDisplayName("名".repeat(31)))
        assertNull(validateListName("工作"))
        assertNotNull(validateListName(""))
        assertNull(validateTagName("重要"))
        assertNotNull(validateTagName("标".repeat(21)))
    }

    @Test
    fun taskTitleRules() {
        assertNull(validateTaskTitle("写周报"))
        assertNotNull(validateTaskTitle("   "))
        assertNotNull(validateTaskTitle("字".repeat(201)))
    }
}
