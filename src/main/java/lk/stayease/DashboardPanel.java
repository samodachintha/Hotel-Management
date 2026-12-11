package lk.stayease;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;

/** Dashboard tab: hotel summary and room availability check. */
public final class DashboardPanel extends JPanel {
    private final HotelService service;
    private final JLabel summary = new JLabel(" ");

    public DashboardPanel(HotelService service, Runnable onRefresh) {
        super(new BorderLayout(12, 12));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        summary.setFont(summary.getFont().deriveFont(Font.PLAIN, 16f));
        summary.setVerticalAlignment(SwingConstants.TOP);
        add(summary, BorderLayout.CENTER);

        JPanel buttons = UiHelper.buttonRow(
            UiHelper.button("Find available rooms", this::findAvailable),
            UiHelper.button("Refresh", onRefresh)
        );
        add(buttons, BorderLayout.SOUTH);
    }

    public void refresh() {
        summary.setText(String.format(Locale.ROOT,
            "<html><h2>Front Desk Overview</h2>"
                + "Total rooms: %d (Active: %d)<br>"
                + "Registered guests: %d<br><br>"
                + "Confirmed reservations: %d<br>"
                + "Checked in: %d<br>"
                + "Checked out: %d<br>"
                + "Cancelled: %d<br><br>"
                + "Total revenue: <b>$%.2f</b></html>",
            service.countRooms(),
            service.countActiveRooms(),
            service.countGuests(),
            service.countReservations(Reservation.Status.CONFIRMED),
            service.countReservations(Reservation.Status.CHECKED_IN),
            service.countReservations(Reservation.Status.CHECKED_OUT),
            service.countReservations(Reservation.Status.CANCELLED),
            service.calculateTotalRevenue()));
    }

    private void findAvailable() {
        JTextField start = new JTextField(LocalDate.now().toString());
        JTextField end = new JTextField(LocalDate.now().plusDays(1).toString());
        JSpinner guests = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
        JPanel form = UiHelper.form("Check-in (YYYY-MM-DD)", start, "Check-out (YYYY-MM-DD)", end, "Guests", guests);
        if (JOptionPane.showConfirmDialog(null, form, "Find available rooms", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        UiHelper.safely(() -> {
            LocalDate from = LocalDate.parse(start.getText().trim());
            LocalDate to = LocalDate.parse(end.getText().trim());
            ArrayList<Room> found = service.findAvailableRooms(from, to, (Integer) guests.getValue());
            if (found.isEmpty()) {
                UiHelper.info("No rooms are available for those dates.");
                return;
            }
            ArrayList<String> lines = new ArrayList<>();
            for (Room r : found) {
                lines.add(r + String.format(Locale.ROOT, " - $%.2f/night", r.getNightlyRate()));
            }
            UiHelper.info("Available rooms:\n\n" + String.join("\n", lines));
        });
    }
}
