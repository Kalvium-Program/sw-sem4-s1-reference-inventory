package app;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AuthTest extends TestBase {

    @Test
    void loginWithCorrectPasswordReturnsTokenAndRoles() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"manager\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.roles[0]").value("MANAGER"));
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"manager\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void passwordsAreStoredHashed() {
        String hash = jdbc.queryForObject("select password_hash from users where username = 'admin'", String.class);
        org.junit.jupiter.api.Assertions.assertTrue(hash.startsWith("$2"), "expected a bcrypt hash");
        org.junit.jupiter.api.Assertions.assertNotEquals("Password@123", hash);
    }

    @Test
    void registerCreatesStaffUserOnly() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newbie\",\"password\":\"Password@123\",\"fullName\":\"New Person\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles[0]").value("STAFF"));
    }

    @Test
    void duplicateUsernameIsConflict() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Password@123\",\"fullName\":\"Copy\"}"))
                .andExpect(status().isConflict());
    }
}
