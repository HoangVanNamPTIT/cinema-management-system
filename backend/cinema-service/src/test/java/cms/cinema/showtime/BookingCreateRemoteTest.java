package cms.cinema.showtime;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class BookingCreateRemoteTest {
    @Test
    void absentAndExhaustedBudgetNeverBecomeTerminalOrOpenTheCircuit() {
        var transport = mock(BookingCoordinationTransport.class);
        var registry = CircuitBreakerRegistry.ofDefaults();
        var remote = new BookingCreateRemote(transport, JsonMapper.builder().build(), registry);
        var identity = new BookingCreateRemote.Identity(UUID.randomUUID(), 1, 7, 2);
        var origin = URI.create("http://127.0.0.1");
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(
                new BookingCoordinationTransport.Reply(0, "", BookingCoordinationTransport.Failure.BUDGET_EXHAUSTED));
        for (int i = 0; i < 5; i++) {
            assertNull(remote.query(origin, identity, System.nanoTime()).state());
        }
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(new BookingCoordinationTransport.Reply(
                404, "{\"status\":404,\"code\":\"BK_COORDINATION_OPERATION_NOT_FOUND\"}", null));
        assertFalse(remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline()).absent());
        String problem = """
                {"status":404,"code":"BK_COORDINATION_OPERATION_NOT_FOUND","type":"about:blank",
                "title":"Not Found","detail":"Missing","instance":"/internal/v1/coordination-operations/%s",
                "timestamp":"2026-11-30T01:00:00.123456Z","correlationId":"550e8400-e29b-41d4-a716-446655440000"}
                """.formatted(identity.id());
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(
                new BookingCoordinationTransport.Reply(404, problem, null));
        for (int i = 0; i < 6; i++) {
            var result = remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline());
            assertNull(result.state());
            assertNull(result.result());
            assertTrue(result.absent());
        }
        assertEquals(6, registry.find("CB02").orElseThrow().getMetrics().getNumberOfSuccessfulCalls());
        verify(transport, times(12)).query(any(), any(), any(), anyLong());
    }

    @Test
    void ignoresAuthenticationOpensOnWrongFenceThenRecovers() throws InterruptedException {
        var transport = mock(BookingCoordinationTransport.class);
        var registry = CircuitBreakerRegistry.ofDefaults();
        var remote = new BookingCreateRemote(transport, JsonMapper.builder().build(), registry);
        var identity = new BookingCreateRemote.Identity(UUID.randomUUID(), 1, 7, 2);
        var origin = URI.create("http://127.0.0.1");
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(
                new BookingCoordinationTransport.Reply(403, "{\"status\":403,\"code\":\"SYS_ACCESS_DENIED\"}", null));
        for (int i = 0; i < 5; i++) {
            assertNull(remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline()).state());
        }
        String body = """
                {"operationId":"%s","showtimeId":1,"scheduleVersion":7,"fencingToken":2,
                 "operationType":"CREATE_BOOKING","operationState":"COMPLETED","blockedAt":null,
                 "result":{"resultType":"BOOKING_CREATED","orderId":1}}
                """.formatted(identity.id());
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(
                new BookingCoordinationTransport.Reply(200, body, null));
        assertEquals("COMPLETED", remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline()).state());
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(new BookingCoordinationTransport.Reply(
                200, body.replace("\"fencingToken\":2", "\"fencingToken\":1"), null));
        for (int i = 0; i < 5; i++) {
            assertNull(remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline()).state());
        }
        assertNull(remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline()).state());
        verify(transport, times(10)).query(any(), any(), any(), anyLong());
        Thread.sleep(10_100);
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(
                new BookingCoordinationTransport.Reply(200, body, null));
        for (int i = 0; i < 3; i++) {
            assertEquals("COMPLETED", remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline()).state());
        }
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(
                new BookingCoordinationTransport.Reply(503, "", null));
        assertNull(remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline()).state());
        assertNull(remote.query(origin, identity, BookingCoordinationTransport.workflowDeadline()).state());
        verify(transport, times(15)).query(any(), any(), any(), anyLong());
    }
}
