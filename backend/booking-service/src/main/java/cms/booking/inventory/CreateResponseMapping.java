package cms.booking.inventory;

import java.util.UUID;
import tools.jackson.databind.JsonNode;

final class CreateResponseMapping {
    private CreateResponseMapping() {}

    static Reply durable(UUID operation, long authenticatedOwner, long storedOwner, boolean sameContext,
            String admissionDisposition, boolean uncertain, String state, JsonNode result) {
        if (authenticatedOwner != storedOwner) {
            return problem(404, "BK_SHOWTIME_NOT_FOUND");
        }
        if (!sameContext) {
            return problem(409, "CS_COORDINATION_CONTEXT_MISMATCH");
        }
        if (uncertain || state == null) {
            return unknown();
        }
        return switch (state) {
            case "IN_PROGRESS" -> result == null || result.isNull()
                    ? new Reply(202, null, operation, null) : unknown();
            case "COMPLETED" -> completed(admissionDisposition, result);
            case "REJECTED" -> rejected(result);
            case "ABORTED" -> exact(result, "ABORTED") && "CO_SAFE_ABORTED".equals(result.path("reasonCode").asString())
                    ? problem(409, "SYS_OPERATION_ABORTED") : unknown();
            default -> unknown();
        };
    }

    static Reply beforeAdmission(String code) {
        if (code == null) {
            return unknown();
        }
        return switch (code) {
            case "CS_SHOWTIME_NOT_FOUND" -> problem(404, "BK_SHOWTIME_NOT_FOUND");
            case "CS_SHOWTIME_INVALID_STATE", "CS_SHOWTIME_ALREADY_STARTED", "CS_SHOWTIME_MOVIE_HIDDEN" ->
                    problem(409, "BK_SHOWTIME_NOT_ELIGIBLE");
            case "CS_COORDINATION_GUARD_BUSY", "CS_COORDINATION_CONTEXT_MISMATCH", "CS_SCHEDULE_VERSION_MISMATCH",
                    "BK_INVENTORY_VERSION_MISMATCH" -> problem(409, code);
            case "SYS_DEPENDENCY_UNAVAILABLE" -> problem(503, code);
            case "SYS_INTERNAL_ERROR", "BK_INVENTORY_INCONSISTENT" -> problem(500, code);
            default -> unknown();
        };
    }

    private static Reply completed(String disposition, JsonNode result) {
        if (exact(result, "BOOKING_CREATED")) {
            var order = result.path("orderId");
            if (order.isIntegralNumber() && order.canConvertToLong() && order.asLong() > 0) {
                if ("NEW".equals(disposition) || "REPLAY".equals(disposition)) {
                    return new Reply("NEW".equals(disposition) ? 201 : 200, null, null, order.asLong());
                }
            }
        }
        return unknown();
    }

    private static Reply rejected(JsonNode result) {
        if (!exact(result, "REJECTED")) {
            return unknown();
        }
        String code = result.path("errorCode").asString();
        return switch (code) {
            case "BK_SHOWTIME_NOT_ELIGIBLE", "BK_SEAT_UNAVAILABLE" -> problem(409, code);
            case "BK_SEAT_NOT_IN_SHOWTIME" -> problem(422, code);
            default -> unknown();
        };
    }

    private static boolean exact(JsonNode result, String type) {
        return result != null && result.isObject() && result.size() == 2
                && type.equals(result.path("resultType").asString());
    }

    private static Reply unknown() {
        return problem(503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    private static Reply problem(int status, String code) {
        return new Reply(status, code, null, null);
    }

    // A successful order ID selects the current owner-scoped order representation at the HTTP boundary.
    record Reply(int status, String code, UUID operationId, Long orderId) {}
}
