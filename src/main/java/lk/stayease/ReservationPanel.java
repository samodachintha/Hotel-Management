package lk.stayease;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;

/** Reservations tab: create, edit, filter, check in/out, cancel, and view invoice. */
public final class ReservationPanel extends JPanel {
    private final HotelService service;
    private final Runnable onChange;
    private final DefaultTableModel model = UiHelper.tableModel("ID", "Guest", "Room", "Guests", "Check-in", "Check-out", "Nights", "Status", "Total");
    private final JTable table = new JTable(model);
    private final JTextField searchField = new JTextField(14);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All", "CONFIRMED", "CHECKED_IN", "CHECKED_OUT", "CANCELLED"});

    public ReservationPanel(HotelService service, Runnable onChange) {
        super(new BorderLayout(8, 8));
        this.service = service;
        this.onChange = onChange;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        statusFilter.addActionListener(e -> refresh());
        JPanel top = UiHelper.buttonRow(
            new JLabel("Search:"), searchField,
            new JLabel("Status:"), statusFilter,
            UiHelper.button("Search", this::refresh),
            UiHelper.button("Reset", () -> { searchField.setText(""); statusFilter.setSelectedIndex(0); refresh(); })
        );
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttons = UiHelper.buttonRow(
            UiHelper.button("New reservation", () -> reservationForm(null)),
            UiHelper.button("Edit selected", this::editSelected),
            UiHelper.button("View invoice", this::viewInvoice),
            UiHelper.button("Check in", this::checkInSelected),
            UiHelper.button("Check out", this::checkOutSelected),
            UiHelper.button("Cancel selected", this::cancelSelected)
        );
        add(buttons, BorderLayout.SOUTH);
    }

    public void refresh() {
        model.setRowCount(0);
        String status = String.valueOf(statusFilter.getSelectedItem());
        for (Reservation r : service.searchReservations(searchField.getText(), status)) {
            model.addRow(new Object[]{
                r.getId(), r.getGuest().getName(), r.getRoom().getNumber(),
                r.getGuestCount(), r.getCheckIn(), r.getCheckOut(),
                r.getNights(), r.getStatus(), String.format(Locale.ROOT, "%.2f", r.getTotal())
            });
        }
    }

    private Reservation selectedReservation() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiHelper.info("Select a reservation first.");
            return null;
        }
        String id = String.valueOf(model.getValueAt(row, 0));
        return service.findReservationById(id);
    }

    private void editSelected() {
        Reservation r = selectedReservation();
        if (r != null) reservationForm(r);
    }

    private void viewInvoice() {
        Reservation r = selectedReservation();
        if (r == null) return;
        String text = String.format(Locale.ROOT,
            "Reservation ID: %s\nStatus: %s\n\nGuest: %s\nEmail: %s\nPhone: %s\n\nRoom: %s\nGuests: %d\nCheck-in: %s\nCheck-out: %s\nNights: %d\nRate / night: $%.2f\nTotal: $%.2f",
            r.getId(), r.getStatus(), r.getGuest().getName(), r.getGuest().getEmail(), r.getGuest().getPhone(),
            r.getRoom(), r.getGuestCount(), r.getCheckIn(), r.getCheckOut(), r.getNights(),
            r.getRoom().getNightlyRate(), r.getTotal());
        UiHelper.info(text);
    }

    private void checkInSelected() {
        Reservation r = selectedReservation();
        if (r == null) return;
        UiHelper.safely(() -> { service.checkIn(r.getId()); onChange.run(); });
    }

    private void checkOutSelected() {
        Reservation r = selectedReservation();
        if (r == null) return;
        UiHelper.safely(() -> { service.checkOut(r.getId()); onChange.run(); });
    }

    private void cancelSelected() {
        Reservation r = selectedReservation();
        if (r == null) return;
        UiHelper.safely(() -> { service.cancelReservation(r.getId()); onChange.run(); });
    }

    private void reservationForm(Reservation existing) {
        ArrayList<Room> availableRooms = new ArrayList<>();
        for (Room r : service.getRooms()) {
            if (r.isActive() || (existing != null && existing.getRoom() == r)) availableRooms.add(r);
        }
        if (availableRooms.isEmpty()) {
            UiHelper.info("Add or activate a room first.");
            return;
        }

        JComboBox<Room> room = new JComboBox<>(availableRooms.toArray(new Room[0]));
        JTextField name = new JTextField(existing == null ? "" : existing.getGuest().getName());
        JTextField email = new JTextField(existing == null ? "" : existing.getGuest().getEmail());
        JTextField phone = new JTextField(existing == null ? "" : existing.getGuest().getPhone());
        JTextField start = new JTextField(existing == null ? LocalDate.now().toString() : existing.getCheckIn().toString());
        JTextField end = new JTextField(existing == null ? LocalDate.now().plusDays(1).toString() : existing.getCheckOut().toString());
        JSpinner guests = new JSpinner(new SpinnerNumberModel(existing == null ? 1 : existing.getGuestCount(), 1, 10, 1));
        if (existing != null) room.setSelectedItem(existing.getRoom());

        JPanel form = UiHelper.form("Room", room, "Guest name", name, "Email", email, "Phone", phone,
            "Check-in (YYYY-MM-DD)", start, "Check-out (YYYY-MM-DD)", end, "Guests", guests);
        String heading = existing == null ? "New reservation" : "Edit reservation " + existing.getId();
        if (JOptionPane.showConfirmDialog(null, form, heading, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        UiHelper.safely(() -> {
            Room selected = (Room) room.getSelectedItem();
            if (selected == null) throw new IllegalArgumentException("Choose a room.");
            LocalDate checkIn = LocalDate.parse(start.getText().trim());
            LocalDate checkOut = LocalDate.parse(end.getText().trim());
            if (existing == null) service.createReservation(selected.getNumber(), name.getText(), email.getText(), phone.getText(), checkIn, checkOut, (Integer) guests.getValue());
            else service.updateReservation(existing.getId(), selected.getNumber(), name.getText(), email.getText(), phone.getText(), checkIn, checkOut, (Integer) guests.getValue());
            onChange.run();
        });
    }
}
