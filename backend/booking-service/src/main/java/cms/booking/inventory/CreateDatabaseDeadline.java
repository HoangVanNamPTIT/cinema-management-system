package cms.booking.inventory;

import java.sql.SQLException;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class CreateDatabaseDeadline {
    private final JdbcTransactionManager transactions;
    private final DataSource dataSource;

    CreateDatabaseDeadline(JdbcTemplate jdbc) {
        this.dataSource = jdbc.getDataSource();
        this.transactions = new JdbcTransactionManager(dataSource);
    }

    <T> T execute(long deadline, Supplier<T> work) {
        long stop = deadline - TimeUnit.MILLISECONDS.toNanos(100);
        remainingMillis(stop);
        var transaction = new TransactionTemplate(transactions);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return transaction.execute(status -> {
            var holder = (ConnectionHolder) TransactionSynchronizationManager.getResource(dataSource);
            int millis = remainingMillis(stop);
            holder.setTimeoutInMillis(millis);
            networkTimeout(holder, millis);
            T result = work.get();
            networkTimeout(holder, remainingMillis(stop));
            return result;
        });
    }

    private static int remainingMillis(long stop) {
        long millis = TimeUnit.NANOSECONDS.toMillis(stop - System.nanoTime());
        if (millis < 1) {
            throw new TransactionTimedOutException("CREATE database budget expired");
        }
        return Math.toIntExact(millis);
    }

    private static void networkTimeout(ConnectionHolder holder, int millis) {
        try {
            // Connector/J can spend two socket-read intervals handling a blocked statement.
            // Leave time for both within the transaction budget. Hikari resets the timeout on return.
            holder.getConnection().setNetworkTimeout(Runnable::run, Math.max(1, millis / 2));
        } catch (SQLException failure) {
            throw new DataAccessResourceFailureException("Could not set CREATE database timeout", failure);
        }
    }
}
