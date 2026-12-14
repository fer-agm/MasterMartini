package cl.mastermartini.contact;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.mastermartini.contact.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Registro, login con JWT y permisos de cada endpoint de usuarios. */
@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtService jwt;

    private static String uniqueEmail() { return "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.cl"; }

    private static String registerJson(String email, String role, String code) {
        return """
                {"name":"Usuario Prueba","email":"%s","password":"Prueba123","role":"%s","phone":"+56 9 1234 5678",
                 "rut":"12.345.678-5","businessType":"Panadería","businessSize":"Micro","accessCode":"%s"}"""
                .formatted(email, role, code);
    }

    /** Registra y devuelve el JSON de la respuesta. */
    private String register(String email, String role, String code) throws Exception {
        return mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, role, code)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void registerReturnsUserWithTokenAndNeverThePasswordHash() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(uniqueEmail(), "CLIENT", "")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        String email = uniqueEmail();
        register(email, "CLIENT", "");
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email.toUpperCase(), "CLIENT", "")))
                .andExpect(status().isConflict());
    }

    @Test
    void staffRegistrationNeedsTheRightAccessCode() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(uniqueEmail(), "MARKETING", "codigo-malo")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(uniqueEmail(), "CHEF", "")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(uniqueEmail(), "MARKETING", "MKT-TEST")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("MARKETING"));
    }

    @Test
    void invalidRegistrationReturns400() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"ab\",\"email\":\"mal\",\"password\":\"123\",\"role\":\"CLIENT\",\"phone\":\"1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginReturnsTokenAndWrongPasswordIs401() throws Exception {
        String email = uniqueEmail();
        register(email, "CLIENT", "");

        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Prueba123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nadie@test.cl\",\"password\":\"Prueba123\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- GET /api/users: solo Marketing ----------

    @Test
    void listWithoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void listWithGarbageOrTamperedTokenReturns401() throws Exception {
        mvc.perform(get("/api/users").header("Authorization", "Bearer basura")).andExpect(status().isUnauthorized());
        String tampered = jwt.issue(1L, "MARKETING", "Mkt") + "x";   // firma alterada
        mvc.perform(get("/api/users").header("Authorization", "Bearer " + tampered)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users").header("Authorization", jwt.issue(1L, "MARKETING", "Mkt")))   // sin "Bearer "
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clientAndChefCannotListUsers() throws Exception {
        mvc.perform(get("/api/users").header("Authorization", "Bearer " + jwt.issue(5L, "CLIENT", "Cliente")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/users").header("Authorization", "Bearer " + jwt.issue(6L, "CHEF", "Chef")))
                .andExpect(status().isForbidden());
    }

    @Test
    void marketingListsUsersWithoutSecrets() throws Exception {
        register(uniqueEmail(), "CLIENT", "");
        mvc.perform(get("/api/users").param("role", "CLIENT")
                        .header("Authorization", "Bearer " + jwt.issue(1L, "MARKETING", "Mkt")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").exists())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[0].token").doesNotExist());
    }

    // ---------- PUT /api/users/{id}/quiz: solo el propio usuario ----------

    @Test
    void quizCanOnlyBeSavedByItsOwner() throws Exception {
        String json = register(uniqueEmail(), "CLIENT", "");
        int id = JsonPath.read(json, "$.id");
        String ownToken = "Bearer " + JsonPath.read(json, "$.token");
        String body = "{\"answers\":\"0:Videos técnicos|1:Pastelería\"}";

        mvc.perform(put("/api/users/" + id + "/quiz").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        mvc.perform(put("/api/users/" + id + "/quiz").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + jwt.issue(id + 1000L, "CLIENT", "Otro")))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/users/" + id + "/quiz").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + jwt.issue(1L, "MARKETING", "Mkt")))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/users/" + id + "/quiz").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", ownToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizAnswers").value("0:Videos técnicos|1:Pastelería"));
    }
}
