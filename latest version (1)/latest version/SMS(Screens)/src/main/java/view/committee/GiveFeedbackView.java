package view.committee;

import controller.committee.GiveFeedbackController;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import model.repository.FeedbackRepository.PendingRequest;
import view.shared.committee.SmsBaseScreenTemplate;
import view.shared.committee.Theme;

/** Committee form for answering pending student feedback requests. */
public final class GiveFeedbackView extends SmsBaseScreenTemplate {
    private final GiveFeedbackController controller;
    private final JComboBox<PendingRequest> requests = new JComboBox<>();
    private final JTextArea requestText = new JTextArea(4, 40);
    private final JTextArea reply = new JTextArea(6, 40);
    private final JButton save = createActionButton("Save Feedback");

    public GiveFeedbackView(GiveFeedbackController controller) {
        super("Give Feedback", "Give Feedback");
        this.controller = controller;
        JPanel form = new JPanel(new BorderLayout(0, 12));
        form.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(new JLabel("Pending student requests"), BorderLayout.NORTH);
        Theme.styleCombo(requests);
        top.add(requests, BorderLayout.CENTER);
        form.add(top, BorderLayout.NORTH);
        JPanel body = new JPanel(new java.awt.GridLayout(2, 1, 0, 12));
        requestText.setEditable(false);
        for (JTextArea area : new JTextArea[]{requestText, reply}) {
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
        }
        JPanel requestPanel = new JPanel(new BorderLayout(0, 5));
        requestPanel.add(new JLabel("Student request"), BorderLayout.NORTH);
        requestPanel.add(new JScrollPane(requestText), BorderLayout.CENTER);
        JPanel replyPanel = new JPanel(new BorderLayout(0, 5));
        replyPanel.add(new JLabel("Feedback reply"), BorderLayout.NORTH);
        replyPanel.add(new JScrollPane(reply), BorderLayout.CENTER);
        body.add(requestPanel);
        body.add(replyPanel);
        form.add(body, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(save);
        form.add(actions, BorderLayout.SOUTH);
        contentPanel.add(form, BorderLayout.CENTER);
        requests.addActionListener(event -> showRequest());
        save.addActionListener(event -> saveReply());
        reload();
    }

    private void reload() {
        requests.removeAllItems();
        try { controller.pending().forEach(requests::addItem); }
        catch (java.sql.SQLException e) {
            JOptionPane.showMessageDialog(this, "Could not load feedback requests.", "Give Feedback", JOptionPane.WARNING_MESSAGE);
        }
        showRequest();
    }

    private void showRequest() {
        PendingRequest selected = (PendingRequest) requests.getSelectedItem();
        requestText.setText(selected == null ? "No pending requests." : selected.message());
        save.setEnabled(selected != null);
    }

    private void saveReply() {
        String error = controller.reply((PendingRequest) requests.getSelectedItem(), reply.getText());
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Give Feedback", JOptionPane.WARNING_MESSAGE);
            return;
        }
        reply.setText("");
        reload();
        showFinalSuccess("Feedback saved for the student.");
    }
}
