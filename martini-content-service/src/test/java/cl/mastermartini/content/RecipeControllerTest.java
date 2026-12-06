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
             "videoUrl":"https://www.youtube.com/watch?v=u-PrzOYszH4","authorName":"Chef Demo"}""";

    /** Crea una receta como el usuario indicado y devuelve su id. */
    private int createAs(String userId, String role) throws Exception {
        String body = mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", userId).header("X-User-Role", role).content(VALID))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void chefCreatesRecipeAndItIsListed() throws Exception {
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "2").header("X-User-Role", "CHEF").content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.authorId").value(2))
                .andExpect(jsonPath("$.title").value("Brownie de chocolate"))
                .andExpect(jsonPath("$.createdAt").isNumber());

        mvc.perform(get("/api/recipes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").exists());
    }

    @Test
    void clientCannotCreateRecipe() throws Exception {
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "3").header("X-User-Role", "CLIENT").content(VALID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void missingIdentityHeadersReturn401() throws Exception {
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidDataReturns400WithFieldErrors() throws Exception {
        String invalid = """
                {"title":"ab","category":"","description":"corta","ingredients":"x","steps":"y"}""";
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "2").header("X-User-Role", "CHEF").content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.fields.title").exists())
                .andExpect(jsonPath("$.fields.description").exists())
                .andExpect(jsonPath("$.fields.steps").exists());
    }

    @Test
    void authorCanUpdateButAnotherChefCannotAndMarketingCan() throws Exception {
        int id = createAs("2", "CHEF");
        String changed = VALID.replace("Brownie de chocolate", "Brownie editado");

        mvc.perform(put("/api/recipes/" + id).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "2").header("X-User-Role", "CHEF").content(changed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Brownie editado"))
                .andExpect(jsonPath("$.authorId").value(2));

        mvc.perform(put("/api/recipes/" + id).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "9").header("X-User-Role", "CHEF").content(changed))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/recipes/" + id).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "5").header("X-User-Role", "MARKETING").content(changed))
                .andExpect(status().isOk());
    }

    @Test
    void deleteRemovesRecipeAndSecondDeleteIs404() throws Exception {
        int id = createAs("2", "CHEF");

        mvc.perform(delete("/api/recipes/" + id).header("X-User-Id", "9").header("X-User-Role", "CHEF"))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/recipes/" + id).header("X-User-Id", "2").header("X-User-Role", "CHEF"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/recipes/" + id)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/recipes/" + id).header("X-User-Id", "2").header("X-User-Role", "CHEF"))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "2").header("X-User-Role", "CHEF").content("{no es json"))
                .andExpect(status().isBadRequest());
    }
}
