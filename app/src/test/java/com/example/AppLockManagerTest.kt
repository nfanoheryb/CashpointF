package com.example

import android.content.SharedPreferences
import com.example.security.AppLockManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class InMemorySharedPreferences : SharedPreferences {
    private val map = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = map.toMutableMap()
    override fun getString(key: String?, defValue: String?): String? = (map[key] as? String) ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (map[key] as? MutableSet<String>) ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = (map[key] as? Boolean) ?: defValue
    override fun contains(key: String?): Boolean = map.containsKey(key)

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private val removals = mutableSetOf<String>()
        private var clearAll = false

        override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
        override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
        override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
        override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
        override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
        override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
        override fun remove(key: String?) = apply { if (key != null) removals.add(key) }
        override fun clear() = apply { clearAll = true }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (clearAll) map.clear()
            removals.forEach { map.remove(it) }
            map.putAll(pending)
        }
    }

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
}

class AppLockManagerTest {

    private lateinit var lockManager: AppLockManager

    @Before
    fun setup() {
        lockManager = AppLockManager(InMemorySharedPreferences())
    }

    @Test
    fun `enable lock verifies 4-digit pin and offline recovery code`() {
        assertFalse(lockManager.isLockEnabled())

        val recoveryCode = lockManager.enableLockWithPin("2580")
        assertTrue(lockManager.isLockEnabled())
        assertTrue(recoveryCode.startsWith("CPF-"))
        assertTrue(lockManager.hasRecoveryCode())

        assertTrue(lockManager.verifyPin("2580"))
        assertFalse(lockManager.verifyPin("1234"))
        assertFalse(lockManager.verifyPin("258"))

        assertTrue(lockManager.verifyRecoveryCode(recoveryCode))
        assertTrue(lockManager.verifyRecoveryCode(recoveryCode.lowercase().replace("-", "")))
        assertFalse(lockManager.verifyRecoveryCode("CPF-0000-0000"))
    }

    @Test
    fun `change pin and regenerate recovery code invalidates old secrets`() {
        val firstRecovery = lockManager.enableLockWithPin("1122")
        lockManager.changePin("3344")

        assertFalse(lockManager.verifyPin("1122"))
        assertTrue(lockManager.verifyPin("3344"))
        assertTrue(lockManager.verifyRecoveryCode(firstRecovery))

        val secondRecovery = lockManager.regenerateRecoveryCode()
        assertNotEquals(firstRecovery, secondRecovery)
        assertTrue(lockManager.verifyRecoveryCode(secondRecovery))
        assertFalse(lockManager.verifyRecoveryCode(firstRecovery))

        lockManager.setAutoLockOnBackground(false)
        assertEquals(false, lockManager.isAutoLockOnBackground())

        lockManager.disableLock()
        assertFalse(lockManager.isLockEnabled())
        assertFalse(lockManager.verifyPin("3344"))
    }
}
