package cms.cinema.room;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "physical_seats")
public class PhysicalSeat {
    protected PhysicalSeat() {
    }

    PhysicalSeat(long roomId, int rowNumber, int columnNumber) {
        this.roomId = roomId;
        this.rowNumber = rowNumber;
        this.columnNumber = columnNumber;
        this.seatCode = code(rowNumber, columnNumber);
    }

    static String code(int rowNumber, int columnNumber) {
        return Character.toString('A' + rowNumber - 1) + columnNumber;
    }

    long id() { return id; }
    int rowNumber() { return rowNumber; }
    int columnNumber() { return columnNumber; }
    String seatCode() { return seatCode; }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "`row_number`", nullable = false)
    private Integer rowNumber;

    @Column(name = "column_number", nullable = false)
    private Integer columnNumber;

    @Column(name = "seat_code", nullable = false, length = 20)
    private String seatCode;
}
