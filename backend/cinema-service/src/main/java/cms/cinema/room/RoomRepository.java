package cms.cinema.room;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface RoomRepository extends JpaRepository<ScreeningRoom, Long> {
    List<ScreeningRoom> findAllByOrderByIdAsc();
}
