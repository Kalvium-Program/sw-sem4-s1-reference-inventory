package app;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ApprovalWorkflowTest extends TestBase {

    private int raise(String user, int productId, int qty) throws Exception {
        String body = mvc.perform(as(user, post("/api/purchase-requests")
                        .content("{\"productId\":" + productId + ",\"quantity\":" + qty + ",\"reason\":\"needed\"}")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void fullFlowRaiseApproveReceiveUpdatesStockAndMovement() throws Exception {
        int stockBefore = jdbc.queryForObject("select stock from products where id = 4", Integer.class);
        int id = raise("staff", 4, 25);
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/approve").content("{\"note\":\"ok\"}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/receive")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RECEIVED"));

        Assertions.assertEquals(stockBefore + 25, jdbc.queryForObject("select stock from products where id = 4", Integer.class));
        Assertions.assertEquals(1, jdbc.queryForObject(
                "select count(*) from stock_movements where reference_request_id = ? and quantity_change = 25", Integer.class, id));
    }

    @Test
    void managerCannotApproveOwnRequest() throws Exception {
        int id = raise("manager", 4, 5);
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/approve")))
                .andExpect(status().isForbidden());
    }

    @Test
    void cannotApproveTwiceOrReceiveBeforeApproval() throws Exception {
        int id = raise("staff", 4, 5);
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/receive"))).andExpect(status().isConflict());
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/approve"))).andExpect(status().isOk());
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/approve"))).andExpect(status().isConflict());
    }

    @Test
    void rejectedRequestCannotBeReceived() throws Exception {
        int id = raise("staff", 4, 5);
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/reject").content("{\"note\":\"no\"}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/receive"))).andExpect(status().isConflict());
    }

    @Test
    void staffSeeOnlyTheirOwnRequests() throws Exception {
        mvc.perform(as("staff", get("/api/purchase-requests?size=50"))).andExpect(jsonPath("$.total").value(4));
        mvc.perform(as("priya", get("/api/purchase-requests?size=50"))).andExpect(jsonPath("$.total").value(2));
        mvc.perform(as("manager", get("/api/purchase-requests?size=50"))).andExpect(jsonPath("$.total").value(6));
    }

    @Test
    void staffCannotOpenSomeoneElsesRequest() throws Exception {
        mvc.perform(as("priya", get("/api/purchase-requests/1"))).andExpect(status().isForbidden());
    }

    @Test
    void onlyOwnerCanCancelAndOnlyWhenPending() throws Exception {
        int id = raise("staff", 4, 5);
        mvc.perform(as("priya", post("/api/purchase-requests/" + id + "/cancel"))).andExpect(status().isForbidden());
        mvc.perform(as("staff", post("/api/purchase-requests/" + id + "/cancel")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(as("staff", post("/api/purchase-requests/" + id + "/cancel"))).andExpect(status().isConflict());
    }

    @Test
    void invalidQuantityIsRejected() throws Exception {
        mvc.perform(as("staff", post("/api/purchase-requests").content("{\"productId\":4,\"quantity\":0,\"reason\":\"x\"}")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void receiveIsAllOrNothing() throws Exception {
        int id = raise("staff", 4, 25);
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/approve"))).andExpect(status().isOk());
        // Make the movement insert fail, then check that stock and status did not change.
        jdbc.execute("alter table stock_movements add constraint force_fail check (quantity_change < 0) not valid");
        mvc.perform(as("manager", post("/api/purchase-requests/" + id + "/receive"))).andExpect(status().isConflict());
        Assertions.assertEquals(9, jdbc.queryForObject("select stock from products where id = 4", Integer.class));
        Assertions.assertEquals("APPROVED", jdbc.queryForObject("select status from purchase_requests where id = ?", String.class, id));
    }
}
