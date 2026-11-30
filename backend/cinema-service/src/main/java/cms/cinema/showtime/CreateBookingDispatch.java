package cms.cinema.showtime;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class CreateBookingDispatch {
    private final CreateBookingAdmission admission;
    private final CreateDatabaseDeadline database;
    private final BookingCreateRemote remote;
    private final CreateBookingCompletion completion;

    CreateBookingDispatch(CreateBookingAdmission admission, CreateDatabaseDeadline database, BookingCreateRemote remote, CreateBookingCompletion completion) {
        this.admission = admission;
        this.database = database;
        this.remote = remote;
        this.completion = completion;
    }

    Submission submit(URI origin, UUID operation, long showtime, long version, long user, List<Long> seats,
            UUID correlation, long deadline) {
        var committed = database.execute(deadline, () -> admission.admit(operation, showtime, version, user, seats));
        if (!committed.created()) {
            return new Submission(committed, Disposition.REPLAY, committed.terminalResult() == null, null);
        }
        var observed = remote.dispatch(origin, committed, correlation, deadline);
        boolean terminal = CreateBookingCompletion.validResult(observed.state(), observed.result())
                && database.execute(deadline, () -> completion.complete(operation, showtime, version,
                        committed.fence(), observed.state(), observed.result()));
        return new Submission(committed, Disposition.NEW, !terminal && !"IN_PROGRESS".equals(observed.state()),
                terminal ? observed : null);
    }

    enum Disposition { NEW, REPLAY }

    record Submission(CreateBookingAdmission.Admission admission, Disposition admissionDisposition, boolean uncertain,
                      BookingCreateRemote.Outcome terminal) {}
}
