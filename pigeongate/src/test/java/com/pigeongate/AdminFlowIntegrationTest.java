package com.pigeongate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AdminFlowIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("pigeonflag.jwt.secret", () -> "test-secret-test-secret-test-secret-test-secret");
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void registerCreateFlagAndEvaluate() throws Exception {
        String email = "alice+" + System.nanoTime() + "@example.com";

        String registerBody = """
                {"email":"%s","password":"correct horse","displayName":"Alice"}
                """.formatted(email);
        MvcResult registered = mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(registerBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andReturn();
        String token = json.readTree(registered.getResponse().getContentAsString())
                .get("token").asText();

        MvcResult projectResult = mvc.perform(post("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"My Product\",\"description\":\"demo\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long projectId = json.readTree(projectResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult envsResult = mvc.perform(get("/api/v1/admin/projects/" + projectId + "/environments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode envs = json.readTree(envsResult.getResponse().getContentAsString());
        assertThat(envs.size()).isEqualTo(3);
        Long envId = envs.get(0).get("id").asLong();

        MvcResult keyResult = mvc.perform(post("/api/v1/admin/projects/" + projectId
                        + "/environments/" + envId + "/api-keys")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"server\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").exists())
                .andReturn();
        String apiToken = json.readTree(keyResult.getResponse().getContentAsString()).get("token").asText();

        String flagBody = """
                {"flagKey":"checkout-v2","description":"new checkout","defaultEnabled":false,
                 "rules":[{"type":"user_list","userIds":["alice"],"enabled":true}]}
                """;
        mvc.perform(post("/api/v1/admin/projects/" + projectId
                        + "/environments/" + envId + "/flags")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(flagBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.flagKey").value("checkout-v2"));

        mvc.perform(post("/api/v1/evaluate")
                        .header("X-API-Key", apiToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"flagKey\":\"checkout-v2\",\"userId\":\"alice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.reason").value("USER_LIST_MATCH"));

        mvc.perform(post("/api/v1/evaluate")
                        .header("X-API-Key", apiToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"flagKey\":\"checkout-v2\",\"userId\":\"bob\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.reason").value("DEFAULT"));

        mvc.perform(post("/api/v1/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"flagKey\":\"checkout-v2\",\"userId\":\"alice\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cannotAccessAnotherUsersProject() throws Exception {
        String tokenA = registerUser("a+" + System.nanoTime() + "@example.com");
        String tokenB = registerUser("b+" + System.nanoTime() + "@example.com");

        MvcResult created = mvc.perform(post("/api/v1/admin/projects")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"A's project\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long projectId = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/v1/admin/projects/" + projectId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mvc.perform(patch("/api/v1/admin/projects/" + projectId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"hijacked\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/v1/admin/projects/" + projectId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    private String registerUser(String email) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"correct horse\"}";
        MvcResult result = mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
