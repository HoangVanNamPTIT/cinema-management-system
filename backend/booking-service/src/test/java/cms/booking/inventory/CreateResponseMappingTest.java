package cms.booking.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class CreateResponseMappingTest {
    private final UUID operation = UUID.randomUUID();
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void freshAndReplayedSuccessSelectCurrentOrderOnlyForItsOwner() {
        var result = json.readTree("{\"resultType\":\"BOOKING_CREATED\",\"orderId\":42}");
        var fresh = CreateResponseMapping.durable(operation, 1, 1, true, "NEW", false, "COMPLETED", result);
        assertEquals(new CreateResponseMapping.Reply(201, null, null, 42L), fresh);
        assertEquals(200, CreateResponseMapping.durable(operation, 1, 1, true, "REPLAY", false, "COMPLETED", result).status());
        assertEquals("SYS_OPERATION_OUTCOME_UNKNOWN",
                CreateResponseMapping.durable(operation, 1, 1, true, null, false, "COMPLETED", result).code());
        var concealed = CreateResponseMapping.durable(operation, 2, 1, false, "REPLAY", false, "COMPLETED", result);
        assertEquals(404, concealed.status());
        assertNull(concealed.orderId());
        assertEquals("CS_COORDINATION_CONTEXT_MISMATCH",
                CreateResponseMapping.durable(operation, 1, 1, false, "REPLAY", false, "COMPLETED", result).code());
    }

    @Test
    void distinguishesPendingFromUnknownAndMapsOnlyContractedTerminalResults() {
        assertEquals(new CreateResponseMapping.Reply(202, null, operation, null),
                CreateResponseMapping.durable(operation, 1, 1, true, "NEW", false, "IN_PROGRESS", null));
        assertEquals("SYS_OPERATION_OUTCOME_UNKNOWN",
                CreateResponseMapping.durable(operation, 1, 1, true, null, true, "IN_PROGRESS", null).code());
        assertTerminal("ABORTED", "{\"resultType\":\"ABORTED\",\"reasonCode\":\"CO_SAFE_ABORTED\"}", 409, "SYS_OPERATION_ABORTED");
        for (String code : java.util.List.of("BK_SHOWTIME_NOT_ELIGIBLE", "BK_SEAT_UNAVAILABLE", "BK_SEAT_NOT_IN_SHOWTIME")) {
            assertTerminal("REJECTED", "{\"resultType\":\"REJECTED\",\"errorCode\":\"" + code + "\"}",
                    "BK_SEAT_NOT_IN_SHOWTIME".equals(code) ? 422 : 409, code);
        }
        assertTerminal("REJECTED", "{\"resultType\":\"REJECTED\",\"errorCode\":\"SYS_ACCESS_DENIED\"}",
                503, "SYS_OPERATION_OUTCOME_UNKNOWN");
        assertTerminal("COMPLETED", "{\"resultType\":\"BOOKING_CREATED\",\"orderId\":0}", 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    @Test
    void translatesOnlyApprovedPreAdmissionOutcomes() {
        assertEquals("BK_SHOWTIME_NOT_FOUND", CreateResponseMapping.beforeAdmission("CS_SHOWTIME_NOT_FOUND").code());
        assertEquals("BK_SHOWTIME_NOT_ELIGIBLE", CreateResponseMapping.beforeAdmission("CS_SHOWTIME_MOVIE_HIDDEN").code());
        assertEquals("SYS_DEPENDENCY_UNAVAILABLE", CreateResponseMapping.beforeAdmission("SYS_DEPENDENCY_UNAVAILABLE").code());
        assertEquals("SYS_OPERATION_OUTCOME_UNKNOWN", CreateResponseMapping.beforeAdmission("SYS_ACCESS_DENIED").code());
    }

    private void assertTerminal(String state, String result, int status, String code) {
        assertEquals(new CreateResponseMapping.Reply(status, code, null, null),
                CreateResponseMapping.durable(operation, 1, 1, true, "REPLAY", false, state, json.readTree(result)));
    }
}
