package com.codeair.mhe.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class BackupCryptoTest {
    @Test
    fun `encrypt then decrypt returns original`() {
        val plain = "projects chats settings".toByteArray()
        val encrypted = ByteArrayOutputStream()
        BackupCrypto.encrypt(ByteArrayInputStream(plain), encrypted, "sahi-password")
        assertTrue(BackupCrypto.isEncrypted(encrypted.toByteArray()))
        assertFalse(encrypted.toByteArray().toString(Charsets.UTF_8).contains("projects"))
        val restored = ByteArrayOutputStream()
        BackupCrypto.decrypt(ByteArrayInputStream(encrypted.toByteArray()), restored, "sahi-password")
        assertArrayEquals(plain, restored.toByteArray())
    }

    @Test
    fun `wrong password fails`() {
        val encrypted = ByteArrayOutputStream()
        BackupCrypto.encrypt(ByteArrayInputStream("data".toByteArray()), encrypted, "right")
        try {
            BackupCrypto.decrypt(ByteArrayInputStream(encrypted.toByteArray()), ByteArrayOutputStream(), "wrong")
            fail("wrong password must fail")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }
}
