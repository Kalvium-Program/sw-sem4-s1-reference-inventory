package app;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;

class ProductApiTest extends TestBase {

    @Test
    void validCreateReturns201AndWritesOpeningMovement() throws Exception {
        mvc.perform(as("manager", post("/api/products").content("""
                {"sku":"new-1","name":"New Item","category":"pantry","price":99.5,"stock":7,"reorderLevel":3,"supplierId":4}""")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("NEW-1"))
                .andExpect(jsonPath("$.category").value("PANTRY"));
        Integer n = jdbc.queryForObject("select count(*) from stock_movements m join products p on p.id = m.product_id where p.sku = 'NEW-1'", Integer.class);
        org.junit.jupiter.api.Assertions.assertEquals(1, n);
    }

    @Test
    void invalidRequestReturns400WithFieldErrors() throws Exception {
        mvc.perform(as("manager", post("/api/products").content("""
                {"sku":"","name":"","category":"X","price":-1,"stock":-3,"reorderLevel":0,"supplierId":1}""")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void missingProductReturns404() throws Exception {
        mvc.perform(as("staff", get("/api/products/9999")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(containsString("9999")));
    }

    @Test
    void duplicateSkuReturns409() throws Exception {
        mvc.perform(as("manager", post("/api/products").content("""
                {"sku":"STN-001","name":"Dup","category":"STATIONERY","price":5,"stock":1,"reorderLevel":0,"supplierId":1}""")))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownSupplierReturns404() throws Exception {
        mvc.perform(as("manager", post("/api/products").content("""
                {"sku":"ZZZ-1","name":"Nope","category":"X","price":5,"stock":1,"reorderLevel":0,"supplierId":999}""")))
                .andExpect(status().isNotFound());
    }

    @Test
    void paginationAndSortingWork() throws Exception {
        mvc.perform(as("staff", get("/api/products?size=5&page=1&sortBy=price&direction=desc")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.total").value(24));
    }

    @Test
    void categoryFilterWorks() throws Exception {
        mvc.perform(as("staff", get("/api/products?category=furniture&size=20")))
                .andExpect(jsonPath("$.total").value(4));
    }

    @Test
    void lowStockReportListsOnlyProductsAtOrBelowReorderLevel() throws Exception {
        mvc.perform(as("staff", get("/api/reports/low-stock")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].sku").value("CLN-003"));
    }

    @Test
    void stockCannotGoBelowZero() throws Exception {
        mvc.perform(as("manager", post("/api/products/4/adjust-stock").content("{\"change\":-100,\"note\":\"too much\"}")))
                .andExpect(status().isConflict());
        Integer stock = jdbc.queryForObject("select stock from products where id = 4", Integer.class);
        org.junit.jupiter.api.Assertions.assertEquals(9, stock);
    }

    @Test
    void issueStockReducesStockAndRecordsAMovement() throws Exception {
        mvc.perform(as("manager", post("/api/products/4/issue-stock").content("{\"quantity\":4,\"note\":\"For the lab\"}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(5));
        mvc.perform(as("staff", get("/api/stock-movements?productId=4")))
                .andExpect(jsonPath("$.content[0].type").value("ISSUE"))
                .andExpect(jsonPath("$.content[0].quantityChange").value(-4));
    }

    @Test
    void issueMoreThanInStockIs409AndChangesNothing() throws Exception {
        mvc.perform(as("manager", post("/api/products/4/issue-stock").content("{\"quantity\":50,\"note\":\"Too many\"}")))
                .andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(9, jdbc.queryForObject("select stock from products where id = 4", Integer.class));
        org.junit.jupiter.api.Assertions.assertEquals(0, jdbc.queryForObject(
                "select count(*) from stock_movements where type = 'ISSUE'", Integer.class));
    }

    @Test
    void issueStockRollsBackWhenTheMovementCannotBeSaved() throws Exception {
        jdbc.execute("alter table stock_movements add constraint force_fail check (quantity_change > 0) not valid");
        mvc.perform(as("manager", post("/api/products/4/issue-stock").content("{\"quantity\":2,\"note\":\"x\"}")))
                .andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(9, jdbc.queryForObject("select stock from products where id = 4", Integer.class));
    }

    @Test
    void stockBelowFilterUsesTheDerivedQuery() throws Exception {
        mvc.perform(as("staff", get("/api/products?stockBelow=10&size=50")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(8));
    }
}
