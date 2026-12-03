package app;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Bad input and odd requests must give a clear 4xx in the standard format, never a 500. */
class RobustnessTest extends TestBase {

    @Test
    void wrongHttpMethodIs405() throws Exception {
        mvc.perform(delete("/api/auth/login")).andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void wrongContentTypeIs415() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void brokenJsonIs400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingBodyIs400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
    }

    @Test
    void textWhereANumberIsExpectedIs400() throws Exception {
        mvc.perform(as("staff", get("/api/products/abc"))).andExpect(status().isBadRequest());
    }

    @Test
    void unknownPathWithoutLoginIs401() throws Exception {
        mvc.perform(get("/api/nothing")).andExpect(status().isUnauthorized());
    }

    @Test
    void veryLongTextIsRejected() throws Exception {
        String longName = "x".repeat(500);
        mvc.perform(as("manager", post("/api/products").content(
                "{\"sku\":\"LONG-1\",\"name\":\"" + longName + "\",\"category\":\"X\",\"price\":5,\"stock\":1,\"reorderLevel\":0,\"supplierId\":1}")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void hugeQuantityIsRejected() throws Exception {
        mvc.perform(as("staff", post("/api/purchase-requests").content("{\"productId\":4,\"quantity\":99999999,\"reason\":\"x\"}")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pageSizeIsCapped() throws Exception {
        mvc.perform(as("staff", get("/api/products?size=100000"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));
    }

    @Test
    void usernameIsNotCaseSensitive() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"Manager\",\"password\":\"Password@123\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"ADMIN\",\"password\":\"Password@123\",\"fullName\":\"Copy\"}")).andExpect(status().isConflict());
    }

    @Test
    void productWithOpenRequestsCannotBeRemoved() throws Exception {
        mvc.perform(as("manager", delete("/api/products/2"))).andExpect(status().isConflict());
    }

    @Test
    void supplierWithActiveProductsCannotBeRemoved() throws Exception {
        mvc.perform(as("manager", delete("/api/suppliers/1"))).andExpect(status().isConflict());
    }

    @Test
    void errorResponsesNeverShowStackTraces() throws Exception {
        String body = mvc.perform(as("manager", get("/api/products/9999"))).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertFalse(body.contains("Exception") || body.contains("at app."), body);
    }

    @Test
    void pageMayBeEmbeddedInLessons() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(header().doesNotExist("X-Frame-Options"))
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("frame-ancestors")));
    }

    @Test
    void healthCanBeReadFromAnotherSite() throws Exception {
        mvc.perform(get("/actuator/health").header("Origin", "https://lessons.example.com"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }
}
