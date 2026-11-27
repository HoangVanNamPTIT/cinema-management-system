package cms.booking.ticket;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "tickets")
public class BookingTicket {
    protected BookingTicket() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ticket_code", nullable = false, length = 36)
    private UUID ticketCode;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;
}
