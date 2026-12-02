package app.service;

import java.sql.Connection;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The demo is shared by many people, so anyone can change the data. This puts it back to the starting state:
 * all tables are emptied and the same demo data that Flyway loads (V2) is loaded again. It runs when an ADMIN asks
 * for it and every night.
 */
@Service
public class DemoDataService {
    private static final Logger log = LoggerFactory.getLogger(DemoDataService.class);

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final boolean scheduled;

    public DemoDataService(JdbcTemplate jdbc, DataSource dataSource,
                           @Value("${app.demo.reset-enabled:true}") boolean scheduled) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.scheduled = scheduled;
    }

    @Transactional
    public void reset() {
        jdbc.execute("TRUNCATE stock_movements, purchase_requests, products, suppliers, user_roles, users, roles RESTART IDENTITY CASCADE");
        Connection c = DataSourceUtils.getConnection(dataSource);
        try {
            ScriptUtils.executeSqlScript(c, new ClassPathResource("db/migration/V2__seed_data.sql"));
        } finally {
            DataSourceUtils.releaseConnection(c, dataSource);
        }
        jdbc.update("UPDATE users SET demo = TRUE WHERE username IN ('admin', 'manager', 'staff', 'priya')");
        log.info("Demo data was reset");
    }

    /** 03:00 India time (21:30 UTC) by default. */
    @Scheduled(cron = "${app.demo.reset-cron:0 30 21 * * *}", zone = "UTC")
    void nightlyReset() {
        if (scheduled) reset();
    }
}
