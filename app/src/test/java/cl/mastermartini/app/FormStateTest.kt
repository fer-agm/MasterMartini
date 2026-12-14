package cl.mastermartini.app

import cl.mastermartini.app.domain.FormState
import cl.mastermartini.app.domain.Forms
import org.junit.Assert.*
import org.junit.Test

/** Formularios validados: mensajes de error, estado "tocado", reinicio y reglas por rol. */
class FormStateTest {

    /** Llena los campos comunes del registro con datos válidos. */
    private fun FormState.fillValidRegister() {
        set("name", "Ana Pérez"); set("email", "ana@correo.cl"); set("phone", "+56 9 1234 5678")
        set("password", "Cliente123"); set("confirm", "Cliente123")
    }

    // ---- Login ----
    @Test fun loginInvalidWhenEmpty() {
        val f = Forms.login()
        assertFalse(f.validateAll())
        assertEquals("El correo es obligatorio", f.error("email"))
        assertEquals("Ingresa tu contraseña", f.error("password"))
    }
    @Test fun loginValid() {
        val f = Forms.login()
        f.set("email", "ana@correo.cl"); f.set("password", "x")
        assertTrue(f.validateAll())
    }

    // ---- Comportamiento general ----
    @Test fun errorsAreHiddenUntilFieldIsTouched() {
        val f = Forms.login()
        assertNull(f.error("email"))                      // aún no lo toca
        f.set("email", "mal")
        assertEquals("Formato inválido (ej: nombre@correo.cl)", f.error("email"))
    }
    @Test fun isValidNeedsTouchedAndCorrectValue() {
        val f = Forms.login()
        assertFalse(f.isValid("email"))
        f.set("email", "ana@correo.cl")
        assertTrue(f.isValid("email"))
    }
    @Test fun resetClearsValuesAndErrors() {
        val f = Forms.login()
        f.set("email", "mal")
        f.reset()
        assertEquals("", f.value("email"))
        assertNull(f.error("email"))
    }

    // ---- Nombre ----
    @Test fun nameRules() {
        val f = Forms.contact()
        f.set("name", "An");   assertEquals("Mínimo 3 caracteres", f.error("name"))
        f.set("name", "Ana1"); assertEquals("Solo letras y espacios", f.error("name"))
        f.set("name", "Ana");  assertNull(f.error("name"))
    }

    // ---- Registro ----
    @Test fun registerClientRequiresValidRut() {
        val f = Forms.register()
        f.fillValidRegister()
        f.set("rut", "12.345.678-9")                       // dígito verificador incorrecto
        assertFalse(f.validateAll())
        assertEquals("RUT inválido (ej: 12.345.678-5)", f.error("rut"))
        f.set("rut", "12.345.678-5")
        assertTrue(f.validateAll())
    }
    @Test fun registerChefNeedsAccessCodeButNotRut() {
        val f = Forms.register()
        f.fillValidRegister()
        f.set("role", "CHEF")
        assertFalse(f.validateAll())
        assertEquals("Ingresa el código de acceso", f.error("code"))
        assertNull(f.error("rut"))                         // el RUT solo se exige a clientes
        f.set("code", "cualquier-codigo")                  // si es el correcto lo decide el servidor
        assertTrue(f.validateAll())
    }
    @Test fun registerMarketingAlsoNeedsACode() {
        val f = Forms.register()
        f.fillValidRegister()
        f.set("role", "MARKETING")
        assertFalse(f.validateAll())
        f.set("code", "x")
        assertTrue(f.validateAll())
    }
    @Test fun registerClientDoesNotNeedACode() {
        val f = Forms.register()
        f.fillValidRegister()
        f.set("rut", "12.345.678-5")
        assertNull(f.error("code"))
        assertTrue(f.validateAll())
    }
    @Test fun passwordConfirmationMustMatch() {
        val f = Forms.register()
        f.set("password", "Cliente123"); f.set("confirm", "Otra12345")
        assertEquals("Las contraseñas no coinciden", f.error("confirm"))
        f.set("confirm", "Cliente123")
        assertNull(f.error("confirm"))
    }

    // ---- Receta ----
    @Test fun recipeRequiredAndMinLength() {
        val f = Forms.recipe()
        assertFalse(f.validateAll())
        assertEquals("El título es obligatorio", f.error("title"))
        f.set("title", "Ab")
        assertEquals("El título debe tener al menos 3 caracteres", f.error("title"))
    }
    @Test fun recipeVideoUrlIsOptionalButMustBeValid() {
        val f = Forms.recipe()
        f.set("videoUrl", "");                 assertNull(f.error("videoUrl"))
        f.set("videoUrl", "no-es-un-enlace");  assertEquals("Enlace inválido (debe comenzar con https://)", f.error("videoUrl"))
        f.set("videoUrl", "https://youtu.be/aqz-KE-bpKQ"); assertNull(f.error("videoUrl"))
    }
    @Test fun recipeValid() {
        val f = Forms.recipe()
        f.set("title", "Brownie")
        f.set("description", "Brownie húmedo de chocolate")
        f.set("ingredients", "Chocolate, huevos, harina")
        f.set("steps", "Mezclar y hornear 25 minutos")
        assertTrue(f.validateAll())
    }

    // ---- Publicación y contacto ----
    @Test fun postBodyNeedsAtLeastTenCharacters() {
        val f = Forms.post()
        f.set("title", "Novedades"); f.set("body", "corto")
        assertFalse(f.validateAll())
        assertEquals("El mensaje debe tener al menos 10 caracteres", f.error("body"))
        f.set("body", "Nuevo video técnico de temperado")
        assertTrue(f.validateAll())
    }
    @Test fun contactFormValid() {
        val f = Forms.contact()
        f.set("name", "Ana Pérez"); f.set("email", "ana@correo.cl"); f.set("message", "Quiero cotizar harina floja")
        assertTrue(f.validateAll())
    }
}
