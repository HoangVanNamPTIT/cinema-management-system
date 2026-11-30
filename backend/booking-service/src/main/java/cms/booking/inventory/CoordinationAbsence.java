package cms.booking.inventory;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import tools.jackson.databind.JsonNode;

final class CoordinationAbsence {
    private CoordinationAbsence() {}

    static boolean valid(JsonNode body, String code, String instance) {
        if (body == null || !body.isObject() || !body.path("status").isIntegralNumber()
                || !body.path("status").canConvertToInt() || body.path("status").asInt() != 404
                || !code.equals(body.path("code").asString()) || !instance.equals(body.path("instance").asString())
                || !strings(body, "type", "title", "detail", "timestamp", "correlationId")
                || !body.path("correlationId").asString().matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")) {
            return false;
        }
        String timestamp = body.path("timestamp").asString();
        if (!timestamp.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,6})?Z")) {
            return false;
        }
        try {
            Instant.parse(timestamp);
        } catch (DateTimeParseException malformed) {
            return false;
        }
        if (body.has("errors")) {
            var errors = body.path("errors");
            if (!errors.isArray()) {
                return false;
            }
            for (var error : errors) {
                if (!strings(error, "field", "code", "message")) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean strings(JsonNode node, String... fields) {
        for (String field : fields) {
            if (!node.path(field).isString()) {
                return false;
            }
        }
        return true;
    }
}
