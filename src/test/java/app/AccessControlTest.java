package app;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;

/** The permission table, one call per role. */
class AccessControlTest extends TestBase {

    private static final String NEW_PRODUCT = """
            {"sku":"TST-001","name":"Test Item","category":"STATIONERY","price":10.5,"stock":5,"reorderLevel":2,"supplierId":1}""";

    @Test
    void noTokenGets401() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedTokenGets401() throws Exception {
        mvc.perform(get("/api/products").header("Authorization", "Bearer " + token("staff") + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void staffCanReadButNotCreateProducts() throws Exception {
        mvc.perform(as("staff", get("/api/products"))).andExpect(status().isOk());
        mvc.perform(as("staff", post("/api/products").content(NEW_PRODUCT))).andExpect(status().isForbidden());
    }

    @Test
    void managerAndAdminCanCreateProducts() throws Exception {
        mvc.perform(as("manager", post("/api/products").content(NEW_PRODUCT))).andExpect(status().isCreated());
        mvc.perform(as("admin", post("/api/products").content(NEW_PRODUCT.replace("TST-001", "TST-002"))))
                .andExpect(status().isCreated());
    }

    @Test
    void onlyAdminCanListUsers() throws Exception {
        mvc.perform(as("admin", get("/api/users"))).andExpect(status().isOk());
        mvc.perform(as("manager", get("/api/users"))).andExpect(status().isForbidden());
        mvc.perform(as("staff", get("/api/users"))).andExpect(status().isForbidden());
    }

    @Test
    void staffCannotApproveOrReceive() throws Exception {
        mvc.perform(as("staff", post("/api/purchase-requests/1/approve"))).andExpect(status().isForbidden());
        mvc.perform(as("staff", post("/api/purchase-requests/1/receive"))).andExpect(status().isForbidden());
    }

    @Test
    void forbiddenResponseUsesTheStandardErrorFormat() throws Exception {
        mvc.perform(as("staff", post("/api/products").content(NEW_PRODUCT)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("Forbidden"));
    }
}
