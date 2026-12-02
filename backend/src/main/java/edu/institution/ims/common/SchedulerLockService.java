package edu.institution.ims.common;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Prevents overlapping or duplicate scheduled job executions across local threads
 * and multi-instance PostgreSQL deployments without blocking other pods.
 */
@Component
public class SchedulerLockService {
    private final JdbcTemplate jdbc;
    private final PlatformTransactionManager transactionManager;
    private final boolean postgres;
    private final ConcurrentHashMap<String, ReentrantLock> localLocks = new ConcurrentHashMap<>();

    public SchedulerLockService(JdbcTemplate jdbc, PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.transactionManager = transactionManager;
        this.postgres = detectPostgres(jdbc.getDataSource());
    }

    public void runWithLock(String lockName, Runnable task) {
        ReentrantLock local = localLocks.computeIfAbsent(lockName, ignored -> new ReentrantLock());
        if (!local.tryLock()) {
            return;
        }
        try {
            if (postgres && transactionManager != null) {
                TransactionTemplate tx = new TransactionTemplate(transactionManager);
                tx.executeWithoutResult(status -> {
                    Boolean acquired = jdbc.queryForObject(
                            "select pg_try_advisory_xact_lock(hashtext(?))", Boolean.class, lockName);
                    if (Boolean.TRUE.equals(acquired)) {
                        task.run();
                    }
                });
            } else {
                task.run();
            }
        } finally {
            local.unlock();
        }
    }

    private static boolean detectPostgres(DataSource dataSource) {
        if (dataSource == null) return false;
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            return product != null && product.toLowerCase().contains("postgresql");
        } catch (Exception ignored) {
            return false;
        }
    }
}
