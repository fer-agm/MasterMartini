package cl.mastermartini.app

import cl.mastermartini.app.data.PasswordHasher
import org.junit.Assert.*
import org.junit.Test

class PasswordHasherTest {

    @Test fun hashIsVerifiedWithTheRightPasswordOnly() {
        val stored = PasswordHasher.hash("Cliente123")
        assertTrue(PasswordHasher.verify("Cliente123", stored))
        assertFalse(PasswordHasher.verify("cliente123", stored))
        assertFalse(PasswordHasher.verify("", stored))
    }

    @Test fun samePasswordGetsADifferentSaltEveryTime() {
        val a = PasswordHasher.hash("Cliente123")
        val b = PasswordHasher.hash("Cliente123")
        assertNotEquals(a, b)                          // sal aleatoria por usuario
        assertTrue(PasswordHasher.verify("Cliente123", a))
        assertTrue(PasswordHasher.verify("Cliente123", b))
    }

    @Test fun storedFormatNeverContainsThePassword() {
        val stored = PasswordHasher.hash("Cliente123")
        assertTrue(stored.startsWith("pbkdf2:"))
        assertFalse(stored.contains("Cliente123"))
        assertEquals(4, stored.split(":").size)
    }

    @Test fun malformedOrTamperedValuesAreRejected() {
        assertFalse(PasswordHasher.verify("x", ""))
        assertFalse(PasswordHasher.verify("x", "basura"))
        assertFalse(PasswordHasher.verify("x", "pbkdf2:abc:AAAA:BBBB"))
        assertFalse(PasswordHasher.verify("x", "pbkdf2:999999999:AAAA:BBBB"))   // iteraciones fuera de rango
        assertFalse(PasswordHasher.verify("x", "otro:60000:AAAA:BBBB"))
    }

    @Test fun legacyHashesAreRecognisedAndStillAccepted() {
        // Formato de versiones anteriores: SHA-256("mm|correo|clave") en hexadecimal
        val legacy = java.security.MessageDigest.getInstance("SHA-256")
            .digest("mm|cliente@demo.cl|Cliente123".toByteArray()).joinToString("") { "%02x".format(it) }
        assertTrue(PasswordHasher.isLegacy(legacy))
        assertTrue(PasswordHasher.matchesLegacy("CLIENTE@demo.cl", "Cliente123", legacy))
        assertFalse(PasswordHasher.matchesLegacy("cliente@demo.cl", "otra", legacy))
        assertFalse(PasswordHasher.isLegacy(PasswordHasher.hash("Cliente123")))
        assertFalse(PasswordHasher.verify("Cliente123", legacy))                 // el formato nuevo no lo acepta como válido
    }
}
