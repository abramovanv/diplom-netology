package ru.diplom_netology;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class IntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void fullFlow_loginUploadListLogout() throws Exception {
        // 1. Логин
        String response = mockMvc.perform(MockMvcRequestBuilders.post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"admin\",\"password\":\"admin\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String token = new ObjectMapper()
                .readTree(response).get("auth-token").asText();

        // 2. Загрузка файла
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", MediaType.TEXT_PLAIN_VALUE, "content".getBytes());

        mockMvc.perform(MockMvcRequestBuilders.multipart("/file")
                        .file(file)
                        .param("filename", "test.txt")
                        .header("auth-token", token))
                .andExpect(status().isOk());

        // 3. Список файлов
        mockMvc.perform(MockMvcRequestBuilders.get("/list")
                        .header("auth-token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filename").value("test.txt"));

        // 4. Скачивание
        mockMvc.perform(MockMvcRequestBuilders.get("/file")
                        .param("filename", "test.txt")
                        .header("auth-token", token))
                .andExpect(status().isOk());

        // 5. Logout
        mockMvc.perform(MockMvcRequestBuilders.post("/logout")
                        .header("auth-token", token))
                .andExpect(status().isOk());

        // 6. Запрос с отозванным токеном → 401
        mockMvc.perform(MockMvcRequestBuilders.get("/list")
                        .header("auth-token", token))
                .andExpect(status().isUnauthorized());
    }
}