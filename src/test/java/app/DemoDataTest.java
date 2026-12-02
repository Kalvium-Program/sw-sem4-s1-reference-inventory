package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;

class DemoDataTest extends TestBase {

    @Test
    void demoAccountRolesAreLocked() throws Exception {
        mvc.perform(as("admin", put("/api/users/2/role").content("{\"role\":\"STAFF\"}")))
                .andExpect(status().isConflict());
        assertEquals("MANAGER", jdbc.queryForObject(
                "select r.name from user_roles ur join roles r on r.id = ur.role_id where ur.user_id = 2", String.class));
    }

    @Test
    void aRegisteredUserCanHaveTheirRoleChanged() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("{\"username\":\"learner\",\"password\":\"Password@123\",\"fullName\":\"Learner\"}"))
                .andExpect(status().isCreated());
        Long id = jdbc.queryForObject("select id from users where username = 'learner'", Long.class);
        mvc.perform(as("admin", put("/api/users/" + id + "/role").content("{\"role\":\"MANAGER\"}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.roles[0]").value("MANAGER"));
    }

    @Test
    void adminResetBringsEverythingBackToTheStart() throws Exception {
        jdbc.execute("delete from stock_movements");
        jdbc.execute("delete from purchase_requests");
        jdbc.execute("update products set active = false");
        jdbc.execute("insert into users (username, password_hash, full_name) values ('junk', 'x', 'Junk')");

        mvc.perform(as("admin", post("/api/admin/reset-demo"))).andExpect(status().isOk());

        assertEquals(24, jdbc.queryForObject("select count(*) from products where active", Integer.class));
        assertEquals(6, jdbc.queryForObject("select count(*) from purchase_requests", Integer.class));
        assertEquals(4, jdbc.queryForObject("select count(*) from users", Integer.class));
        assertEquals(4, jdbc.queryForObject("select count(*) from users where demo", Integer.class));
        mvc.perform(as("manager", get("/api/reports/low-stock"))).andExpect(jsonPath("$.length()").value(8));
    }

    @Test
    void onlyAdminCanReset() throws Exception {
        mvc.perform(as("manager", post("/api/admin/reset-demo"))).andExpect(status().isForbidden());
        mvc.perform(as("staff", post("/api/admin/reset-demo"))).andExpect(status().isForbidden());
    }

    @Test
    void loginStillWorksAfterReset() throws Exception {
        mvc.perform(as("admin", post("/api/admin/reset-demo"))).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("{\"username\":\"manager\",\"password\":\"Password@123\"}")).andExpect(status().isOk());
    }
}
