package cms.cinema.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import tools.jackson.databind.JsonNode;

public final class CinemaInput {
    private CinemaInput() {
    }

    public static void requireFieldCount(JsonNode body, int count) {
        if (body == null || !body.isObject() || body.size() != count) {
            throw invalid();
        }
    }

    public static String name(JsonNode value) {
        if (value == null || !value.isString()) {
            throw invalid();
        }
        String raw = value.asString();
        String name = raw.strip();
        if (name.isEmpty() || raw.codePointCount(0, raw.length()) > 100) {
            throw invalid();
        }
        return name;
    }

    public static int dimension(JsonNode value, int max) {
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
            throw invalid();
        }
        int dimension = value.asInt();
        if (dimension < 1 || dimension > max) {
            throw invalid();
        }
        return dimension;
    }

    public static void requirePositiveId(long id) {
        if (id < 1) {
            throw invalid();
        }
    }

    public static LocalDate date(String value) {
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw invalid();
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException failure) {
            throw invalid();
        }
    }

    public static CinemaRequestException invalid() {
        return new CinemaRequestException(400, "SYS_VALIDATION_FAILED");
    }
}
