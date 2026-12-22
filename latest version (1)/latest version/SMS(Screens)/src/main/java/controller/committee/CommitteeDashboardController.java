package controller.committee;

import view.auth.Login;
import view.shared.DashboardFrame;
import model.repository.UserStore;
import view.committee.AdvertiseScholarshipView;
import view.committee.VerifyApplicationsView;
import view.committee.ScheduleInterviewsView;
import view.committee.ConductInterviewsView;
import javax.swing.JFrame;

/** Handles the buttons on the committee dashboard. */
public class CommitteeDashboardController {
    public void goBack(DashboardFrame dashboard) {
        UserStore.currentUser = null;
        new Login();
        dashboard.dispose();
    }

    public void openOption(String option, JFrame current) {
        if ("Log Out".equals(option)) {
            UserStore.currentUser = null;
            new Login();
            current.dispose();
            return;
        }
        if ("Dashboard".equals(option)) {
            if (!(current instanceof DashboardFrame)) new view.committee.CommitteeDashboard();
            current.dispose();
            return;
        }
        int committeeUserId = UserStore.currentUser == null ? 0 : UserStore.currentUser.userId;
        if ("Advertise Scholarship".equals(option) || "Advertise Scholarships".equals(option)) {
            AdvertiseScholarshipView screen = new AdvertiseScholarshipView();
            AdvertiseScholarshipController controller =
                new AdvertiseScholarshipController(screen, committeeUserId);
            screen.setController(controller);
            new javax.swing.Timer(30_000, event -> controller.refreshStatuses()).start();
            screen.setVisible(true);
            current.dispose();
            return;
        }
        if ("Verify Student Applications".equals(option) || "Verify Applications".equals(option)) {
            VerifyApplicationsController controller = new VerifyApplicationsController(committeeUserId);
            new VerifyApplicationsView(controller).setVisible(true);
            current.dispose();
            return;
        }
        if ("Schedule Interview".equals(option) || "Schedule Interviews".equals(option)) {
            new ScheduleInterviewsView(
                new ScheduleInterviewsController(committeeUserId)).setVisible(true);
            current.dispose();
            return;
        }
        if ("Conduct Interview".equals(option) || "Conduct Interviews".equals(option)) {
            new ConductInterviewsView(
                new ConductInterviewsController(committeeUserId)).setVisible(true);
            current.dispose();
            return;
        }
        if ("Give Feedback".equals(option)) {
            new view.committee.GiveFeedbackView(new GiveFeedbackController(committeeUserId)).setVisible(true);
            current.dispose();
            return;
        }
        if (current instanceof DashboardFrame) {
            ((DashboardFrame) current).showMessage(option + " will be connected when its screen is ready.");
        }
    }
}
