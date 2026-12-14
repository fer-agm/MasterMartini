package cl.mastermartini.app.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hash de la contraseña para el respaldo de inicio de sesión sin conexión (copia local en Room).
 * PBKDF2-HMAC-SHA256 con una sal aleatoria distinta por usuario.
 * Formato guardado: "pbkdf2:<iteraciones>:<sal en Base64>:<hash en Base64>".
 *
 * La contraseña real nunca se guarda: el servidor guarda su propio hash (BCrypt).
 */
object PasswordHasher {
    private const val PREFIX = "pbkdf2"
    private const val ITERATIONS = 60_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256

    fun hash(password: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val key = derive(password, salt, ITERATIONS)
        val enc = Base64.getEncoder()
        return "$PREFIX:$ITERATIONS:${enc.encodeToString(salt)}:${enc.encodeToString(key)}"
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 4 || parts[0] != PREFIX) return false
        val iterations = parts[1].toIntOrNull()?.takeIf { it in 1_000..1_000_000 } ?: return false
        val dec = Base64.getDecoder()
        val salt = runCatching { dec.decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { dec.decode(parts[3]) }.getOrNull() ?: return false
        return MessageDigest.isEqual(expected, derive(password, salt, iterations))   // comparación en tiempo constante
    }

    /** ¿Es el formato antiguo (SHA-256 sin sal, 64 caracteres hexadecimales)? */
    fun isLegacy(stored: String): Boolean =
        stored.length == 64 && stored.all { it in '0'..'9' || it in 'a'..'f' }

    /** Solo para aceptar una vez las cuentas guardadas por versiones anteriores y volver a guardarlas con sal. */
    fun matchesLegacy(email: String, password: String, stored: String): Boolean =
        isLegacy(stored) && stored == MessageDigest.getInstance("SHA-256")
            .digest("mm|${email.lowercase()}|$password".toByteArray())
            .joinToString("") { "%02x".format(it) }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
