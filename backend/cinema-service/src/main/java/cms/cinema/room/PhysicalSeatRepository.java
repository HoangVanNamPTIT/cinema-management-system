package cms.cinema.room;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface PhysicalSeatRepository extends JpaRepository<PhysicalSeat, Long> {
    List<PhysicalSeat> findByRoomIdOrderByRowNumberAscColumnNumberAsc(long roomId);
}
