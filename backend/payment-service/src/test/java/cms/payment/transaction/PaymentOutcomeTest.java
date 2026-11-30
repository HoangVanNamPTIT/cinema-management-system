package cms.payment.transaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.ignoreStubs;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class PaymentOutcomeTest {
    private final UUID id = UUID.randomUUID();
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final PaymentOutcome outcome = new PaymentOutcome(jdbc);

    @ParameterizedTest
    @EnumSource(PaymentTransaction.Outcome.class)
    void completesFromPersistedOutcome(PaymentTransaction.Outcome stored) throws Exception {
        lockedRow("PENDING", stored.name());
        when(jdbc.update(contains("next_processing_at = NULL"), eq(stored.name()), eq(id.toString()))).thenReturn(1);

        assertEquals(Optional.of(PaymentTransaction.Status.valueOf(stored.name())), outcome.complete(id));
        verifyNoMoreInteractions(ignoreStubs(jdbc));
    }

    @Test
    void terminalReplayDoesNotWrite() throws Exception {
        lockedRow("SUCCESS", "SUCCESS");

        assertEquals(Optional.of(PaymentTransaction.Status.SUCCESS), outcome.complete(id));
        verifyNoMoreInteractions(ignoreStubs(jdbc));
    }

    @Test
    void missingTransactionDoesNotWrite() {
        when(jdbc.query(contains("FOR UPDATE"), any(RowMapper.class), eq(id.toString()))).thenReturn(List.of());

        assertEquals(Optional.empty(), outcome.complete(id));
        verifyNoMoreInteractions(ignoreStubs(jdbc));
    }

    private void lockedRow(String status, String simulation) throws Exception {
        var row = mock(ResultSet.class);
        when(row.getString("status")).thenReturn(status);
        when(row.getString("simulation_outcome")).thenReturn(simulation);
        when(jdbc.query(contains("FOR UPDATE"), any(RowMapper.class), eq(id.toString())))
                .thenAnswer(call -> List.of(call.<RowMapper<?>>getArgument(1).mapRow(row, 0)));
    }
}
