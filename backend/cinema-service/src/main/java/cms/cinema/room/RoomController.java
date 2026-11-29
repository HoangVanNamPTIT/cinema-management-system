package cms.cinema.room;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/v1/admin/rooms")
class RoomController {
    private final RoomService rooms;
    private final CinemaHttpProblems problems;

    RoomController(RoomService rooms, CinemaHttpProblems problems) {
        this.rooms = rooms;
        this.problems = problems;
    }

    @PostMapping(consumes = "application/json")
    ResponseEntity<RoomService.Room> create(@RequestBody JsonNode body, HttpServletRequest request) {
        CinemaInput.requireFieldCount(body, 3);
        var room = rooms.create(CinemaInput.name(body.get("name")),
                CinemaInput.dimension(body.get("rowCount"), 26), CinemaInput.dimension(body.get("columnCount"), 30));
        return ResponseEntity.status(201).header("X-Correlation-ID", problems.correlationId(request)).body(room);
    }

    @GetMapping
    ResponseEntity<List<RoomService.Room>> list(HttpServletRequest request) {
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(rooms.list());
    }

    @PutMapping(path = "/{roomId}", consumes = "application/json")
    ResponseEntity<RoomService.Room> rename(@PathVariable("roomId") long id, @RequestBody JsonNode body,
            HttpServletRequest request) {
        CinemaInput.requirePositiveId(id);
        CinemaInput.requireFieldCount(body, 3);
        var room = rooms.rename(id, CinemaInput.name(body.get("name")),
                CinemaInput.dimension(body.get("rowCount"), 26), CinemaInput.dimension(body.get("columnCount"), 30));
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(room);
    }

    @GetMapping("/{roomId}/seats")
    ResponseEntity<RoomService.Layout> layout(@PathVariable("roomId") long roomId, HttpServletRequest request) {
        CinemaInput.requirePositiveId(roomId);
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(rooms.layout(roomId));
    }
}
