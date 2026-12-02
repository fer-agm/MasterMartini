package cl.mastermartini.contact;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ContactMessageControllerTest {

    @Autowired
    private MockMvc mvc;

    private static final String VALID = """
            {"name":"Ana Pérez","email":"ana@correo.cl","message":"Quiero cotizar harina floja"}""";

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void createStoresMessageAndReturns201() throws Exception {
        mvc.perform(post("/api/contact-messages").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Ana Pérez"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void invalidDataReturns400WithFieldErrors() throws Exception {
        String invalid = """
                {"name":"An","email":"correo-malo","message":"corto"}""";
        mvc.perform(post("/api/contact-messages").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.fields.name").exists())
                .andExpect(jsonPath("$.fields.email").exists())
                .andExpect(jsonPath("$.fields.message").exists());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/contact-messages").contentType(MediaType.APPLICATION_JSON).content("{no es json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listReturnsNewestFirst() throws Exception {
        mvc.perform(post("/api/contact-messages").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Primero","email":"uno@correo.cl","message":"Mensaje número uno"}"""));
        mvc.perform(post("/api/contact-messages").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Segundo","email":"dos@correo.cl","message":"Mensaje número dos"}"""));

        mvc.perform(get("/api/contact-messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Segundo"));
    }

    @Test
    void deleteMissingReturns404() throws Exception {
        mvc.perform(delete("/api/contact-messages/999999")).andExpect(status().isNotFound());
    }
}
