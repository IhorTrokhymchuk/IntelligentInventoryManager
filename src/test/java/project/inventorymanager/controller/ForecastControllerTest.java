package project.inventorymanager.controller;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * End-to-end check of the forecasting API on a MySQL test container:
 * synthetic data generation, recommendations, product forecast and accuracy report.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ForecastControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "admin@i.com", authorities = {"ADMIN", "EMPLOYEE"})
    @DisplayName("Demo data -> recommendations -> product forecast -> accuracy report")
    void forecastFlow_withDemoData_returnsExpectedStructure() throws Exception {
        mockMvc.perform(post("/admin/demo-data")
                        .param("seed", "42")
                        .param("products", "20")
                        .param("months", "24"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products").value(20));

        MvcResult recommendations = mockMvc.perform(get("/replenishment/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productsTotal").value(greaterThanOrEqualTo(20)))
                .andExpect(jsonPath("$.serviceLevel").value(0.95))
                .andReturn();
        JsonNode body = objectMapper.readTree(recommendations.getResponse().getContentAsString());
        long productId = body.get("recommendations").get(0).get("productId").asLong();

        mockMvc.perform(get("/forecast/{productId}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(24))
                .andExpect(jsonPath("$.forecast.length()").value(3))
                .andExpect(jsonPath("$.demandClass").exists())
                .andExpect(jsonPath("$.model").exists());

        mockMvc.perform(get("/analytics/forecast-accuracy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overall.length()").value(3))
                .andExpect(jsonPath("$.overall[0].method").value("ADAPTIVE"));
    }

    @Test
    @WithMockUser(username = "admin@i.com", authorities = {"ADMIN", "EMPLOYEE"})
    @DisplayName("Demo data cannot be generated twice")
    void generateDemoData_twice_conflict() throws Exception {
        mockMvc.perform(post("/admin/demo-data").param("products", "5").param("months", "12"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/demo-data").param("products", "5").param("months", "12"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @WithMockUser(username = "user@i.com", authorities = "USER")
    @DisplayName("Forecast is not available without EMPLOYEE authority")
    void getForecast_withoutEmployeeAuthority_forbidden() throws Exception {
        mockMvc.perform(get("/forecast/{productId}", 1L))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user@i.com", authorities = "EMPLOYEE")
    @DisplayName("Demo data generation requires ADMIN authority")
    void generateDemoData_withoutAdminAuthority_forbidden() throws Exception {
        mockMvc.perform(post("/admin/demo-data"))
                .andExpect(status().isForbidden());
    }
}
