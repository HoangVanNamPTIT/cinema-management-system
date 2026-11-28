package cms.cinema.showtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void ignoresAuthenticationButOpensOnWrongFence() {
        var transport = mock(BookingCoordinationTransport.class);
        var remote = new BookingCreateRemote(transport, JsonMapper.builder().build());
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
    }
}
