package cl.mastermartini.content;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class RecipeControllerTest {

    @Autowired
    private MockMvc mvc;

    private static final String VALID = """
            {"title":"Brownie de chocolate","category":"Chocolatería",
             "description":"Un brownie húmedo con chocolate Master Martini",
             "ingredients":"200gr chocolate\\n100gr azúcar","steps":"Derretir el chocolate y mezclar todo",
             "videoUrl":"https://www.youtube.com/watch?v=u-PrzOYszH4"}""";

    private static String chef(long id) { return TestTokens.bearer(id, "CHEF", "Chef " + id); }
    private static String marketing() { return TestTokens.bearer(5, "MARKETING", "Marketing Demo"); }
    private static String client() { return TestTokens.bearer(3, "CLIENT", "Cliente Demo"); }

    /** Crea una receta con el token indicado y devuelve su id. */
    private int createWith(String token) throws Exception {
        String body = mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(VALID))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void healthIsUpWithoutToken() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void chefCreatesRecipeAndAuthorComesFromTheToken() throws Exception {
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", chef(2)).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.authorId").value(2))
                .andExpect(jsonPath("$.authorName").value("Chef 2"))
                .andExpect(jsonPath("$.title").value("Brownie de chocolate"))
                .andExpect(jsonPath("$.createdAt").isNumber());

        mvc.perform(get("/api/recipes").header("Authorization", client()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").exists());
    }

    @Test
    void everyRouteNeedsAToken() throws Exception {
        mvc.perform(get("/api/recipes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/recipes/1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/recipes/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void forgedExpiredAndGarbageTokensAreRejected() throws Exception {
        // Alguien que firma su propio token diciendo ser Marketing: el servicio lo rechaza
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", TestTokens.forged(1, "MARKETING")).content(VALID))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/recipes").header("Authorization", TestTokens.expired(1, "CHEF")))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/recipes").header("Authorization", "Bearer basura"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void oldIdentityHeadersAreNoLongerEnough() throws Exception {
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "1").header("X-User-Role", "MARKETING").content(VALID))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clientCannotCreateRecipe() throws Exception {
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", client()).content(VALID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void invalidDataReturns400WithFieldErrors() throws Exception {
        String invalid = """
                {"title":"ab","category":"","description":"corta","ingredients":"x","steps":"y"}""";
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", chef(2)).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.fields.title").exists())
                .andExpect(jsonPath("$.fields.description").exists())
                .andExpect(jsonPath("$.fields.steps").exists());
    }

    @Test
    void authorCanUpdateButAnotherChefCannotAndMarketingCan() throws Exception {
        int id = createWith(chef(2));
        String changed = VALID.replace("Brownie de chocolate", "Brownie editado");

        mvc.perform(put("/api/recipes/" + id).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", chef(2)).content(changed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Brownie editado"))
                .andExpect(jsonPath("$.authorId").value(2));

        mvc.perform(put("/api/recipes/" + id).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", chef(9)).content(changed))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/recipes/" + id).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", marketing()).content(changed))
                .andExpect(status().isOk());
    }

    @Test
    void deleteRemovesRecipeAndSecondDeleteIs404() throws Exception {
        int id = createWith(chef(2));

        mvc.perform(delete("/api/recipes/" + id).header("Authorization", chef(9)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/recipes/" + id).header("Authorization", client()))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/recipes/" + id).header("Authorization", chef(2)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/recipes/" + id).header("Authorization", client())).andExpect(status().isNotFound());
        mvc.perform(delete("/api/recipes/" + id).header("Authorization", chef(2)))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", chef(2)).content("{no es json"))
                .andExpect(status().isBadRequest());
    }
}
