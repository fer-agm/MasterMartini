package cl.mastermartini.content;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class PostControllerTest {

    @Autowired
    private MockMvc mvc;

    private static final String VALID = """
            {"title":"Nueva línea de productos","body":"Conoce nuestra nueva margarina de hoja para bollería",
             "videoUrl":"","authorName":"Marketing Demo"}""";

    private int createAsMarketing() throws Exception {
        String body = mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "5").header("X-User-Role", "MARKETING").content(VALID))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void marketingCreatesPostAndItIsListed() throws Exception {
        mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "5").header("X-User-Role", "MARKETING").content(VALID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.authorName").value("Marketing Demo"));

        mvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").exists());
    }

    @Test
    void chefAndClientCannotManagePosts() throws Exception {
        mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "2").header("X-User-Role", "CHEF").content(VALID))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "3").header("X-User-Role", "CLIENT").content(VALID))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidPostReturns400() throws Exception {
        mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "5").header("X-User-Role", "MARKETING")
                        .content("{\"title\":\"ab\",\"body\":\"corto\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").exists())
                .andExpect(jsonPath("$.fields.body").exists());
    }

    @Test
    void updateAndDeleteByMarketing() throws Exception {
        int id = createAsMarketing();

        mvc.perform(put("/api/posts/" + id).contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "5").header("X-User-Role", "MARKETING")
                        .content(VALID.replace("Nueva línea de productos", "Título editado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Título editado"));

        mvc.perform(delete("/api/posts/" + id).header("X-User-Id", "2").header("X-User-Role", "CHEF"))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/posts/" + id).header("X-User-Id", "5").header("X-User-Role", "MARKETING"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/posts/" + id)).andExpect(status().isNotFound());
    }
}
