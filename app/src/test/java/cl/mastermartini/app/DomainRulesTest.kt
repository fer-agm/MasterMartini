package cl.mastermartini.app

import cl.mastermartini.app.domain.AccessCodes
import cl.mastermartini.app.domain.Categories
import cl.mastermartini.app.domain.QuizData
import cl.mastermartini.app.domain.UserRole
import cl.mastermartini.app.domain.Validators
import cl.mastermartini.app.domain.Video
import org.junit.Assert.*
import org.junit.Test

/** Reglas de negocio puras: validadores, roles, encuesta y enlaces de video. */
class DomainRulesTest {

    // ---- RUT ----
    @Test fun rutAcceptsCheckDigitK() {
        assertTrue(Validators.isValidRut("6.000.000-K"))
        assertTrue(Validators.isValidRut("6.000.000-k"))      // minúscula también
        assertTrue(Validators.isValidRut("10.000.013-K"))
    }
    @Test fun rutAcceptsCheckDigitZero() {
        assertTrue(Validators.isValidRut("11.111.117-0"))
    }
    @Test fun rutRejectsWrongDigitAndBadLength() {
        assertFalse(Validators.isValidRut("6.000.000-9"))
        assertFalse(Validators.isValidRut("1234567"))          // muy corto
        assertFalse(Validators.isValidRut("1234567890"))       // muy largo
        assertFalse(Validators.isValidRut(""))
    }

    // ---- Teléfono ----
    @Test fun phoneAcceptsCommonFormats() {
        assertTrue(Validators.isValidPhone("912345678"))
        assertTrue(Validators.isValidPhone("+56912345678"))
        assertTrue(Validators.isValidPhone("+56 9 1234-5678"))
    }
    @Test fun phoneRejectsInvalid() {
        assertFalse(Validators.isValidPhone("+56 8 1234 5678"))  // no empieza con 9
        assertFalse(Validators.isValidPhone("9123456"))           // faltan dígitos
        assertFalse(Validators.isValidPhone(""))
    }

    // ---- Correo ----
    @Test fun emailAcceptsAndTrims() {
        assertTrue(Validators.isValidEmail("ana.perez+tag@sub.correo.com"))
        assertTrue(Validators.isValidEmail("  ana@correo.cl  "))
    }
    @Test fun emailRejectsInvalid() {
        assertFalse(Validators.isValidEmail("a b@correo.cl"))
        assertFalse(Validators.isValidEmail("ana@correo"))
        assertFalse(Validators.isValidEmail("@correo.cl"))
        assertFalse(Validators.isValidEmail(""))
    }

    // ---- URL ----
    @Test fun urlRules() {
        assertTrue(Validators.isValidUrl("https://youtu.be/aqz-KE-bpKQ"))
        assertTrue(Validators.isValidUrl("http://master-martini.cl"))
        assertFalse(Validators.isValidUrl("youtube.com"))
        assertFalse(Validators.isValidUrl("ftp://servidor.cl"))
        assertFalse(Validators.isValidUrl("https://"))
    }

    // ---- Contraseña (un mensaje por cada regla) ----
    @Test fun passwordMessages() {
        assertEquals("La contraseña es obligatoria", Validators.passwordError(""))
        assertEquals("Mínimo 8 caracteres", Validators.passwordError("Ab1"))
        assertEquals("Incluye al menos una mayúscula", Validators.passwordError("abcdefg1"))
        assertEquals("Incluye al menos una minúscula", Validators.passwordError("ABCDEFG1"))
        assertEquals("Incluye al menos un número", Validators.passwordError("Abcdefgh"))
        assertNull(Validators.passwordError("Abcdefg1"))
    }

    // ---- Video ----
    @Test fun videoIdFromAllYoutubeFormats() {
        val id = "aqz-KE-bpKQ"
        assertEquals(id, Video.id("https://www.youtube.com/shorts/$id"))
        assertEquals(id, Video.id("https://www.youtube.com/embed/$id"))
        assertEquals(id, Video.id("https://www.youtube.com/watch?feature=share&v=$id"))
    }
    @Test fun videoThumbnail() {
        assertEquals("https://img.youtube.com/vi/aqz-KE-bpKQ/hqdefault.jpg", Video.thumbnail("https://youtu.be/aqz-KE-bpKQ"))
        assertNull(Video.thumbnail("https://vimeo.com/123456"))
        assertNull(Video.thumbnail(""))
    }

    // ---- Encuesta ----
    @Test fun quizStructure() {
        assertEquals(4, QuizData.questions.size)
        assertTrue(QuizData.questions.all { it.options.size >= 2 })
        assertTrue(QuizData.questions[1].multi)                       // "áreas" es de selección múltiple
        assertEquals(Categories.recipe, QuizData.questions[1].options)
    }
    @Test fun quizEncodeWithoutAnswersAndDecodeBack() {
        val empty = QuizData.encode(emptyMap())
        assertEquals("0:|1:|2:|3:", empty)
        assertTrue(QuizData.decode(empty).values.all { it.isEmpty() })
    }
    @Test fun quizDecodeBlankIsEmpty() {
        assertTrue(QuizData.decode("").isEmpty())
    }
    @Test fun quizMultiSelectRoundTrip() {
        val enc = QuizData.encode(mapOf(0 to setOf(2), 1 to setOf(0, 3, 5), 2 to setOf(1), 3 to setOf(0)))
        val dec = QuizData.decode(enc)
        assertEquals(listOf("Cursos de especialidad"), dec[0])
        assertEquals(listOf("Chocolatería", "Bollería", "Galletas"), dec[1])
        assertEquals(listOf("Intermedio"), dec[2])
        assertEquals(listOf("WhatsApp"), dec[3])
    }

    // ---- Roles y códigos ----
    @Test fun rolesAndAccessCodes() {
        assertEquals(3, UserRole.values().size)
        assertEquals("Chef", UserRole.valueOf("CHEF").label)
        assertEquals("CHEF2026", AccessCodes.CHEF)
        assertEquals("MKT2026", AccessCodes.MARKETING)
    }
}
