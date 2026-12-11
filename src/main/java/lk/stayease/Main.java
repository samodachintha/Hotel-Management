package lk.stayease;

import javax.swing.*;
import java.awt.*;

/** Entry point that connects the four tabs to HotelService. */
public final class Main {
    private final HotelService service = new HotelService();
    private DashboardPanel dashboardPanel;
    private ReservationPanel reservationPanel;
    private RoomPanel roomPanel;
    private GuestPanel guestPanel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().show());
    }

    private void show() {
        JFrame frame = new JFrame("StayEase | Hotel Management");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(880, 540));
        frame.setLocationByPlatform(true);

        JLabel title = new JLabel("StayEase Hotel Management", SwingConstants.LEFT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setBorder(BorderFactory.createEmptyBorder(16, 16, 10, 16));

        dashboardPanel = new DashboardPanel(service, this::refreshAll);
        reservationPanel = new ReservationPanel(service, this::refreshAll);
        roomPanel = new RoomPanel(service, this::refreshAll);
        guestPanel = new GuestPanel(service, this::refreshAll);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", dashboardPanel);
        tabs.addTab("Reservations", reservationPanel);
        tabs.addTab("Rooms", roomPanel);
        tabs.addTab("Guests", guestPanel);

        frame.add(title, BorderLayout.NORTH);
        frame.add(tabs, BorderLayout.CENTER);
        refreshAll();
        frame.setVisible(true);
    }

    private void refreshAll() {
        dashboardPanel.refresh();
        reservationPanel.refresh();
        roomPanel.refresh();
        guestPanel.refresh();
    }
}
