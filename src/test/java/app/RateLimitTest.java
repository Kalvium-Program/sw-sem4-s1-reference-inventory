package app;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"app.rate-limit.login-per-minute=5", "app.rate-limit.register-per-minute=3"})
class RateLimitTest extends TestBase {

    @Test
    void sixthWrongLoginInAMinuteIsBlocked() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"admin\",\"password\":\"wrong" + i + "\"}")).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"Password@123\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.title").value("Too many requests"));
    }

    @Test
    void fourthSignUpInAMinuteIsBlocked() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"user" + i + "\",\"password\":\"Password@123\",\"fullName\":\"U\"}")).andExpect(status().isCreated());
        }
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"user9\",\"password\":\"Password@123\",\"fullName\":\"U\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void differentClientAddressesHaveSeparateLimits() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").header("X-Forwarded-For", "10.0.0.1").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"username\":\"admin\",\"password\":\"x\"}")).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").header("X-Forwarded-For", "10.0.0.2").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"Password@123\"}")).andExpect(status().isOk());
    }
}
