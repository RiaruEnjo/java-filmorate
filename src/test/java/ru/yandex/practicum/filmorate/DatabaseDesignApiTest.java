package ru.yandex.practicum.filmorate;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DatabaseDesignApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldExposeCatalogs() throws Exception {
        mockMvc.perform(get("/mpa")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
        mockMvc.perform(get("/mpa/4")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("R"));
        mockMvc.perform(get("/genres")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6));
        mockMvc.perform(get("/genres/2")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Драма"));
        mockMvc.perform(get("/mpa/9999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/genres/9999")).andExpect(status().isNotFound());
    }

    @Test
    void shouldNormalizeFilmCatalogs() throws Exception {
        String body = filmJson(3, "[{\"id\":5},{\"id\":1},{\"id\":5},{\"id\":1,\"name\":\"wrong\"}]");
        String response = mockMvc.perform(post("/films").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mpa.name").value("PG-13"))
                .andExpect(jsonPath("$.genres.length()").value(2))
                .andExpect(jsonPath("$.genres[0].id").value(1))
                .andExpect(jsonPath("$.genres[0].name").value("Комедия"))
                .andExpect(jsonPath("$.genres[1].id").value(5))
                .andReturn().getResponse().getContentAsString();
        int id = objectMapper.readTree(response).get("id").asInt();
        mockMvc.perform(get("/films/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.mpa.name").value("PG-13"))
                .andExpect(jsonPath("$.genres[0].id").value(1));
        String updated = filmJson(4, "[{\"id\":3}]").replaceFirst("\\{", "{\"id\":" + id + ",");
        mockMvc.perform(put("/films").contentType(MediaType.APPLICATION_JSON).content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mpa.name").value("R"))
                .andExpect(jsonPath("$.genres.length()").value(1))
                .andExpect(jsonPath("$.genres[0].id").value(3));
    }

    @Test
    void shouldRejectUnknownCatalogIds() throws Exception {
        mockMvc.perform(post("/films").contentType(MediaType.APPLICATION_JSON)
                        .content(filmJson(10, "[]")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/films").contentType(MediaType.APPLICATION_JSON)
                        .content(filmJson(5, "[{\"id\":500}]")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldKeepFriendshipDirectional() throws Exception {
        int first = createUser("direction-first");
        int second = createUser("direction-second");
        mockMvc.perform(put("/users/{id}/friends/{friendId}", first, second))
                .andExpect(status().isOk());
        mockMvc.perform(get("/users/{id}/friends", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(second));
        mockMvc.perform(get("/users/{id}/friends", second)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/users/{id}", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.friendships[0].status").value("PENDING"));
        mockMvc.perform(put("/users/{id}/friends/{friendId}", second, first))
                .andExpect(status().isOk());
        mockMvc.perform(get("/users/{id}", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.friendships[0].status").value("CONFIRMED"));
        mockMvc.perform(delete("/users/{id}/friends/{friendId}", second, first))
                .andExpect(status().isOk());
        mockMvc.perform(get("/users/{id}/friends", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/users/{id}/friends", second)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/users/{id}", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.friendships[0].status").value("PENDING"));
        mockMvc.perform(delete("/users/{id}/friends/{friendId}", first, second))
                .andExpect(status().isOk());
        mockMvc.perform(get("/users/{id}", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.friendships.length()").value(0));
    }

    private int createUser(String login) throws Exception {
        String body = ("{\"login\":\"%s\",\"email\":\"%s@example.com\","
                + "\"birthday\":\"2000-01-01\"}").formatted(login, login);
        String response = mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asInt();
    }

    private String filmJson(int mpa, String genres) {
        return ("{\"name\":\"Test film\",\"description\":\"Test\","
                + "\"releaseDate\":\"2000-01-01\",\"duration\":100,"
                + "\"mpa\":{\"id\":%d},\"genres\":%s}").formatted(mpa, genres);
    }
}
