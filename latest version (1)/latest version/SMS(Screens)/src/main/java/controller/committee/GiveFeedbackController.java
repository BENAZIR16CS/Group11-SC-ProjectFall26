package controller.committee;

import java.sql.SQLException;
import java.util.List;
import model.repository.FeedbackRepository;
import model.repository.FeedbackRepository.PendingRequest;

/** Coordinates committee replies to student requests. */
public final class GiveFeedbackController {
    private final FeedbackRepository repository = new FeedbackRepository();
    private final int committeeUserId;
    public GiveFeedbackController(int committeeUserId) { this.committeeUserId = committeeUserId; }
    public List<PendingRequest> pending() throws SQLException { return repository.findPending(); }
    public String reply(PendingRequest request, String text) {
        if (committeeUserId <= 0) return "Sign in as a committee member first.";
        if (request == null) return "Select a pending request.";
        String message = text == null ? "" : text.trim();
        if (message.isEmpty() || message.length() > 2000)
            return "Enter a reply of up to 2,000 characters.";
        try { repository.reply(request.id(), committeeUserId, message); return null; }
        catch (SQLException e) { return "Could not save the reply. Refresh the requests and check the database connection."; }
    }
}
