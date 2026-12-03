package com.fleetsphere;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FleetSphereIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String token() throws Exception {
        return token("admin@fleetsphere.com", "Admin@12345");
    }

    private String token(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }

    private JsonNode perform(String method, String url, Object body) throws Exception {
        return performAs(token(), method, url, body);
    }

    private JsonNode performAs(String token, String method, String url, Object body) throws Exception {
        var builder = switch (method) {
            case "POST" -> post(url);
            case "PATCH" -> patch(url);
            default -> get(url);
        };
        builder.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
        if (body != null) builder.content(objectMapper.writeValueAsString(body));
        MvcResult result = mockMvc.perform(builder).andExpect(status().is2xxSuccessful()).andReturn();
        String content = result.getResponse().getContentAsString();
        return content.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(content);
    }

    private String registerVehicle() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        JsonNode vehicle = perform("POST", "/api/vehicles", Map.of(
                "vin", suffix + "VIN01",
                "registrationNumber", "FS-TEST-" + suffix,
                "make", "Volvo",
                "model", "FH16",
                "modelYear", 2024,
                "category", "TRUCK"));
        return vehicle.get("id").asText();
    }

    private String createVerifiedDriver() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        JsonNode user = perform("POST", "/api/users", map(
                "email", "driver-" + suffix.toLowerCase() + "@example.com",
                "password", "Driver@12345",
                "fullName", "Test Driver " + suffix,
                "role", "DRIVER"));
        JsonNode driver = perform("POST", "/api/drivers", map(
                "userId", user.get("id").asText(),
                "licenseNumber", "DL-TEST-" + suffix,
                "licenseExpiry", "2030-01-01"));
        String id = driver.get("id").asText();
        perform("POST", "/api/drivers/" + id + "/verify", map(
                "verificationStatus", "VERIFIED",
                "notes", "Integration test verification"));
        return id;
    }

    @Test
    void adminCanLoginAndReadLiveDashboard() throws Exception {
        JsonNode dashboard = perform("GET", "/api/analytics/dashboard", null);
        assertThat(dashboard.get("totalVehicles").asInt()).isGreaterThan(0);
        assertThat(dashboard.get("monthlyReports").isArray()).isTrue();
    }

    @Test
    void registersVehicleAndAssignsVerifiedDriver() throws Exception {
        String vehicleId = registerVehicle();
        JsonNode assigned = perform("POST", "/api/vehicles/" + vehicleId + "/assign",
                Map.of("driverId", createVerifiedDriver()));
        assertThat(assigned.get("driverName").asText()).contains("Test Driver");
        assertThat(perform("GET", "/api/vehicles/" + vehicleId, null).get("status").asText()).isEqualTo("ASSIGNED");
        perform("POST", "/api/vehicles/" + vehicleId + "/release", Map.of());
    }

    @Test
    void createsApprovesAssignsAndCompletesTrip() throws Exception {
        String vehicleId = registerVehicle();
        String driverId = createVerifiedDriver();
        JsonNode trip = perform("POST", "/api/trips", Map.of(
                "title", "Integration test delivery",
                "pickupLocation", "Pune hub",
                "destinationLocation", "Mumbai depot",
                "scheduledDeparture", "2026-12-10T08:00:00Z",
                "scheduledArrival", "2026-12-10T14:00:00Z",
                "distanceKm", 145.5,
                "cargoDescription", "Test cargo"));
        String tripId = trip.get("id").asText();
        assertThat(perform("POST", "/api/trips/" + tripId + "/approve", Map.of()).get("status").asText()).isEqualTo("APPROVED");
        assertThat(perform("POST", "/api/trips/" + tripId + "/assign",
                Map.of("vehicleId", vehicleId, "driverId", driverId)).get("status").asText()).isEqualTo("ASSIGNED");
        assertThat(perform("POST", "/api/trips/" + tripId + "/start", Map.of()).get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(perform("POST", "/api/trips/" + tripId + "/complete",
                Map.of("actualOdometerKm", 151.0, "notes", "Delivered"))
                .get("status").asText()).isEqualTo("COMPLETED");
    }

    @Test
    void createsAndComparesRoutes() throws Exception {
        String first = perform("POST", "/api/routes", map(
                "name", "Test coastal route", "origin", "Mumbai", "destination", "Goa",
                "distanceKm", 590.0, "estimatedMinutes", 660, "tollCost", 320.0,
                "originLatitude", 19.076, "originLongitude", 72.8777,
                "destinationLatitude", 15.4909, "destinationLongitude", 73.8278,
                "status", "ACTIVE")).get("id").asText();
        String second = perform("POST", "/api/routes", Map.of(
                "name", "Test inland route", "origin", "Pune", "destination", "Nashik",
                "distanceKm", 210.0, "estimatedMinutes", 240, "tollCost", 120.0,
                "status", "ACTIVE")).get("id").asText();
        JsonNode comparison = perform("GET", "/api/routes/compare?ids=" + first + "," + second, null);
        assertThat(comparison.size()).isEqualTo(2);
    }

    @Test
    void submitsAndApprovesExpense() throws Exception {
        JsonNode expense = perform("POST", "/api/expenses", Map.of(
                "category", "TOLL",
                "amount", 425.5,
                "expenseDate", "2026-12-02T10:00:00Z",
                "description", "Integration test toll"));
        String id = expense.get("id").asText();
        String financeToken = token("finance@fleetsphere.com", "Finance@12345");
        JsonNode approved = performAs(financeToken, "PATCH", "/api/expenses/" + id + "/approval",
                Map.of("approved", true, "reason", "Verified receipt"));
        assertThat(approved.get("status").asText()).isEqualTo("APPROVED");
    }

    @Test
    void registersTracksAndDeliversShipment() throws Exception {
        String customerId = perform("GET", "/api/customers?size=5", null).get("content").get(0).get("id").asText();
        JsonNode shipment = perform("POST", "/api/shipments", Map.of(
                "customerId", customerId,
                "origin", "Bengaluru",
                "destination", "Hyderabad",
                "weightKg", 850.0,
                "scheduledDelivery", "2026-12-12T17:00:00Z"));
        String tracking = shipment.get("trackingNumber").asText();
        String id = shipment.get("id").asText();
        assertThat(perform("GET", "/api/shipments/track/" + tracking, null).get("id").asText()).isEqualTo(id);
        assertThat(perform("PATCH", "/api/shipments/" + id + "/status", Map.of("status", "PICKED_UP")).get("status").asText()).isEqualTo("PICKED_UP");
        assertThat(perform("PATCH", "/api/shipments/" + id + "/status", Map.of("status", "IN_TRANSIT")).get("status").asText()).isEqualTo("IN_TRANSIT");
        assertThat(perform("PATCH", "/api/shipments/" + id + "/status", Map.of("status", "OUT_FOR_DELIVERY")).get("status").asText()).isEqualTo("OUT_FOR_DELIVERY");
        assertThat(perform("POST", "/api/shipments/" + id + "/deliver", Map.of(
                "recipientName", "Test recipient",
                "confirmationCode", "INTEGRATION-1")).get("status").asText()).isEqualTo("DELIVERED");
    }

    @Test
    void requestsAndCompletesMaintenanceRepair() throws Exception {
        String vehicleId = registerVehicle();
        JsonNode repair = perform("POST", "/api/maintenance/repairs", Map.of(
                "vehicleId", vehicleId,
                "description", "Integration test brake inspection",
                "priority", "MEDIUM"));
        String id = repair.get("id").asText();
        JsonNode record = perform("POST", "/api/maintenance/complete", Map.of(
                "repairRequestId", id,
                "serviceType", "BRAKE_SERVICE",
                "description", "Replaced brake pads",
                "cost", 5400.0,
                "serviceDate", "2026-12-04T09:00:00Z",
                "downtimeMinutes", 120));
        assertThat(record.get("serviceType").asText()).isEqualTo("BRAKE_SERVICE");
    }

    @Test
    void rejectsUnauthenticatedAccess() throws Exception {
        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void operationsManagerCannotEscalateRoles() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        JsonNode user = perform("POST", "/api/users", map(
                "email", "rbac-" + suffix.toLowerCase() + "@example.com",
                "password", "Driver@12345",
                "fullName", "RBAC Test " + suffix,
                "role", "DRIVER"));
        String opsToken = token("ops@fleetsphere.com", "Ops@12345");
        mockMvc.perform(put("/api/users/" + user.get("id").asText())
                        .header("Authorization", "Bearer " + opsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "SUPER_ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void deactivatedUserTokenIsRejected() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toLowerCase();
        String email = "disabled-" + suffix + "@example.com";
        JsonNode user = perform("POST", "/api/users", map(
                "email", email,
                "password", "Driver@12345",
                "fullName", "Disabled Test " + suffix,
                "role", "DRIVER"));
        String userToken = token(email, "Driver@12345");
        mockMvc.perform(patch("/api/users/" + user.get("id").asText() + "/deactivate")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/vehicles")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void exportsCsvReportsAndListsCompliance() throws Exception {
        MvcResult report = mockMvc.perform(get("/api/reports/vehicles")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(report.getResponse().getContentType()).contains("text/csv");
        assertThat(report.getResponse().getContentAsString()).startsWith("\"VIN\"");
        assertThat(report.getResponse().getHeader("Content-Disposition")).contains("fleetsphere-vehicles");

        JsonNode compliance = perform("GET", "/api/compliance/expiring?days=3650", null);
        assertThat(compliance.isArray()).isTrue();
    }

    @Test
    void driverCannotExportManagementReports() throws Exception {
        String driverToken = token("driver1@fleetsphere.com", "Driver@12345");
        mockMvc.perform(get("/api/reports/vehicles")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void submitterCannotApproveOwnExpense() throws Exception {
        JsonNode expense = perform("POST", "/api/expenses", Map.of(
                "category", "TOLL",
                "amount", 125.0,
                "description", "Self approval guard test"));
        mockMvc.perform(patch("/api/expenses/" + expense.get("id").asText() + "/approval")
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("approved", true))))
                .andExpect(status().isForbidden());
    }
}
