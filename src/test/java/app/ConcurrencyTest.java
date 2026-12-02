package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Many students use the same demo at once. These tests fire requests in parallel and check nothing is lost or doubled. */
class ConcurrencyTest extends TestBase {

    private List<Integer> inParallel(int n, Callable<Integer> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch ready = new CountDownLatch(n);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            futures.add(pool.submit(() -> { ready.countDown(); go.await(); return task.call(); }));
        }
        ready.await();
        go.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : futures) statuses.add(f.get(90, TimeUnit.SECONDS));
        pool.shutdown();
        return statuses;
    }

    private int call(String token, String url, String body) throws Exception {
        return mvc.perform(post(url).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus();
    }

    private int raise(String token, int productId, int qty) throws Exception {
        String res = mvc.perform(post("/api/purchase-requests").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + productId + ",\"quantity\":" + qty + ",\"reason\":\"parallel\"}"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(res, "$.id");
    }

    private long count(String status, List<Integer> all) { return all.stream().filter(s -> s == Integer.parseInt(status)).count(); }

    @Test
    void receivingTheSameRequestTenTimesAtOnceAddsStockOnce() throws Exception {
        String staff = token("staff"), manager = token("manager");
        int before = jdbc.queryForObject("select stock from products where id = 4", Integer.class);
        int id = raise(staff, 4, 25);
        call(manager, "/api/purchase-requests/" + id + "/approve", "{}");

        List<Integer> out = inParallel(10, () -> call(manager, "/api/purchase-requests/" + id + "/receive", ""));

        assertEquals(1, count("200", out), "exactly one receive may succeed: " + out);
        assertEquals(9, count("409", out), "the others must be conflicts: " + out);
        assertEquals(before + 25, jdbc.queryForObject("select stock from products where id = 4", Integer.class));
        assertEquals(1, jdbc.queryForObject("select count(*) from stock_movements where reference_request_id = ?", Integer.class, id));
    }

    @Test
    void approvingTheSameRequestTenTimesAtOnceDecidesOnce() throws Exception {
        String staff = token("staff"), manager = token("manager");
        int id = raise(staff, 4, 5);
        List<Integer> out = inParallel(10, () -> call(manager, "/api/purchase-requests/" + id + "/approve", "{}"));
        assertEquals(1, count("200", out), "exactly one approve may succeed: " + out);
        assertEquals(9, count("409", out), out.toString());
    }

    @Test
    void approveAndRejectAtTheSameTimeDecideOnce() throws Exception {
        String staff = token("staff"), manager = token("manager"), admin = token("admin");
        int id = raise(staff, 4, 5);
        List<Integer> out = inParallel(10, () -> call(id % 2 == 0 ? manager : admin,
                "/api/purchase-requests/" + id + "/" + (Thread.currentThread().getId() % 2 == 0 ? "approve" : "reject"), "{}"));
        assertEquals(1, count("200", out), "only one decision may win: " + out);
    }

    @Test
    void twentyAdjustmentsAtOnceLoseNothing() throws Exception {
        String manager = token("manager");
        int before = jdbc.queryForObject("select stock from products where id = 4", Integer.class);
        List<Integer> out = inParallel(20, () -> call(manager, "/api/products/4/adjust-stock", "{\"change\":1,\"note\":\"parallel\"}"));
        assertEquals(20, count("200", out), "every adjustment should be applied: " + out);
        assertEquals(before + 20, jdbc.queryForObject("select stock from products where id = 4", Integer.class));
        assertEquals(20, jdbc.queryForObject("select count(*) from stock_movements where note = 'parallel'", Integer.class));
    }

    @Test
    void twentyUsersRaisingRequestsAtOnceAllSucceed() throws Exception {
        String staff = token("staff"), priya = token("priya");
        int before = jdbc.queryForObject("select count(*) from purchase_requests", Integer.class);
        List<Integer> out = inParallel(20, () -> call(Thread.currentThread().getId() % 2 == 0 ? staff : priya,
                "/api/purchase-requests", "{\"productId\":4,\"quantity\":2,\"reason\":\"parallel\"}"));
        assertEquals(20, count("201", out), out.toString());
        assertEquals(before + 20, jdbc.queryForObject("select count(*) from purchase_requests", Integer.class));
    }

    @Test
    void sameSkuCreatedTwiceAtOnceGivesOneProduct() throws Exception {
        String manager = token("manager");
        String body = "{\"sku\":\"RACE-1\",\"name\":\"Race\",\"category\":\"X\",\"price\":5,\"stock\":1,\"reorderLevel\":0,\"supplierId\":1}";
        List<Integer> out = inParallel(8, () -> call(manager, "/api/products", body));
        assertEquals(1, count("201", out), out.toString());
        assertEquals(1, jdbc.queryForObject("select count(*) from products where sku = 'RACE-1'", Integer.class));
    }

    @Test
    void sameUsernameRegisteredTwiceAtOnceGivesOneUser() throws Exception {
        String body = "{\"username\":\"samename\",\"password\":\"Password@123\",\"fullName\":\"Same\"}";
        List<Integer> out = inParallel(6, () -> mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus());
        assertEquals(1, count("201", out), out.toString());
        assertEquals(1, jdbc.queryForObject("select count(*) from users where username = 'samename'", Integer.class));
    }
}
