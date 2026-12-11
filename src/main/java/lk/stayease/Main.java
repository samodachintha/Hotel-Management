package lk.stayease;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Pattern;

/** Swing desktop interface; all user actions call HotelService. */
public final class Main {
    private final HotelService service = new HotelService();
    private final DefaultTableModel roomModel = model("Number", "Type", "Capacity", "Rate / night", "Status");
    private final DefaultTableModel reservationModel = model("ID", "Guest", "Room", "Guests", "Check-in", "Check-out", "Nights", "Status", "Total");
    private final DefaultTableModel guestModel = model("Guest ID", "Name", "Email", "Phone", "Bookings");

    private final JTable roomTable = new JTable(roomModel);
    private final JTable reservationTable = new JTable(reservationModel);
    private final JTable guestTable = new JTable(guestModel);

    private final TableRowSorter<DefaultTableModel> roomSorter = new TableRowSorter<>(roomModel);
    private final TableRowSorter<DefaultTableModel> reservationSorter = new TableRowSorter<>(reservationModel);
    private final TableRowSorter<DefaultTableModel> guestSorter = new TableRowSorter<>(guestModel);

    private final JLabel dashboard = new JLabel(" ");
    private final JTextArea activityArea = new JTextArea();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().show());
    }

    private void show() {
        JFrame frame = new JFrame("StayEase | Hotel Management");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(940, 600));
        frame.setLocationByPlatform(true);

        JLabel title = new JLabel("StayEase Hotel Management", SwingConstants.LEFT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 23f));
        title.setBorder(BorderFactory.createEmptyBorder(18, 18, 12, 18));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", dashboardPanel());
        tabs.addTab("Reservations", reservationPanel());
        tabs.addTab("Rooms", roomPanel());
        tabs.addTab("Guests", guestPanel());

        frame.add(title, BorderLayout.NORTH);
        frame.add(tabs, BorderLayout.CENTER);
        refresh();
        frame.setVisible(true);
    }

    private JPanel dashboardPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        dashboard.setFont(dashboard.getFont().deriveFont(Font.PLAIN, 15f));
        dashboard.setVerticalAlignment(SwingConstants.TOP);
        panel.add(dashboard, BorderLayout.NORTH);

        activityArea.setEditable(false);
        activityArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(activityArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Recent Activity Log"));
        panel.add(logScroll, BorderLayout.CENTER);

        JPanel buttons = buttonRow(
            button("Add room", () -> roomForm(null)),
            button("New reservation", () -> reservationForm(null, null)),
            button("Add guest", () -> guestForm(null)),
            button("Today's check-ins", this::showTodaysCheckIns),
            button("Available today", this::showAvailableToday),
            button("Refresh", this::refresh)
        );
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel roomPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        roomTable.setRowSorter(roomSorter);

        JTextField search = new JTextField(14);
        JComboBox<String> typeFilter = new JComboBox<>(new String[]{"All types", "Standard", "Deluxe", "Suite"});
        Runnable applyFilter = () -> applyRoomFilter(search.getText(), String.valueOf(typeFilter.getSelectedItem()));
        onTextChange(search, applyFilter);
        typeFilter.addActionListener(e -> applyFilter.run());

        JPanel top = buttonRow(
            new JLabel("Search room:"), search,
            new JLabel("Type:"), typeFilter,
            button("Clear filter", () -> { search.setText(""); typeFilter.setSelectedIndex(0); })
        );
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(roomTable), BorderLayout.CENTER);

        JPanel row1 = buttonRow(
            button("Add room", () -> roomForm(null)),
            button("Edit selected", () -> withSelectedRoom(this::roomForm)),
            button("Change rate", () -> withSelectedRoom(this::changeRoomRate)),
            button("Toggle status", () -> withSelectedRoom(room -> safely(() -> {
                service.toggleRoomActive(room.getNumber());
                refresh();
            })))
        );
        JPanel row2 = buttonRow(
            button("Remove selected", () -> withSelectedRoom(room -> safely(() -> {
                service.removeRoom(room.getNumber());
                refresh();
            }))),
            button("Room bookings", () -> withSelectedRoom(this::showRoomBookings)),
            button("Find available", this::availabilitySearch)
        );
        JPanel bottom = new JPanel(new GridLayout(2, 1, 0, 4));
        bottom.add(row1);
        bottom.add(row2);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel reservationPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        reservationTable.setRowSorter(reservationSorter);

        JTextField search = new JTextField(16);
        JComboBox<String> status = new JComboBox<>(new String[]{"All statuses", "CONFIRMED", "CHECKED_IN", "CHECKED_OUT", "CANCELLED"});
        Runnable applyFilter = () -> applyReservationFilter(search.getText(), String.valueOf(status.getSelectedItem()));
        onTextChange(search, applyFilter);
        status.addActionListener(e -> applyFilter.run());

        JPanel top = buttonRow(
            new JLabel("Search:"), search,
            new JLabel("Status:"), status,
            button("Clear filter", () -> { search.setText(""); status.setSelectedIndex(0); })
        );
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(reservationTable), BorderLayout.CENTER);

        JPanel row1 = buttonRow(
            button("New reservation", () -> reservationForm(null, null)),
            button("Edit selected", () -> withSelectedReservation(r -> reservationForm(r, null))),
            button("View invoice", () -> withSelectedReservation(this::showInvoice)),
            button("Check in", () -> withSelectedReservation(r -> safely(() -> { service.checkIn(r.getId()); refresh(); }))),
            button("Check out", () -> withSelectedReservation(r -> safely(() -> { service.checkOut(r.getId()); refresh(); })))
        );
        JPanel row2 = buttonRow(
            button("Cancel selected", () -> withSelectedReservation(r -> safely(() -> { service.cancelReservation(r.getId()); refresh(); }))),
            button("Delete selected", () -> withSelectedReservation(r -> safely(() -> { service.removeReservation(r.getId()); refresh(); }))),
            button("Clear cancelled", () -> safely(() -> {
                int removed = service.clearCancelledReservations();
                refresh();
                info(removed == 0 ? "No cancelled reservations to clear." : "Removed " + removed + " cancelled reservation(s).");
            })),
            button("Export CSV", this::exportCsv)
        );
        JPanel bottom = new JPanel(new GridLayout(2, 1, 0, 4));
        bottom.add(row1);
        bottom.add(row2);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel guestPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        guestTable.setRowSorter(guestSorter);

        JTextField search = new JTextField(18);
        onTextChange(search, () -> applyGuestFilter(search.getText()));
        JPanel top = buttonRow(
            new JLabel("Search guest:"), search,
            button("Clear search", () -> search.setText(""))
        );
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(guestTable), BorderLayout.CENTER);

        JPanel buttons = buttonRow(
            button("Add guest", () -> guestForm(null)),
            button("Edit selected", () -> withSelectedGuest(this::guestForm)),
            button("Remove selected", () -> withSelectedGuest(g -> safely(() -> {
                service.removeGuest(g.getGuestId());
                refresh();
            }))),
            button("View bookings", () -> withSelectedGuest(this::showGuestBookings)),
            button("New reservation", () -> withSelectedGuest(g -> reservationForm(null, g)))
        );
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private void roomForm(Room existing) {
        JTextField number = new JTextField(existing == null ? "" : existing.getNumber());
        number.setEditable(existing == null);
        JComboBox<RoomType> type = new JComboBox<>(roomTypes());
        JSpinner capacity = new JSpinner(new SpinnerNumberModel(existing == null ? 2 : existing.getCapacity(), 1, 10, 1));
        if (existing != null) {
            for (int i = 0; i < type.getItemCount(); i++) {
                if (type.getItemAt(i).label().equals(existing.getType().label())) type.setSelectedIndex(i);
            }
        }
        RoomType initialType = (RoomType) type.getSelectedItem();
        double initialRate = existing == null ? initialType.nightlyRate() : existing.getNightlyRate();
        JTextField rate = new JTextField(String.format(Locale.ROOT, "%.2f", initialRate));
        type.addActionListener(e -> {
            RoomType chosen = (RoomType) type.getSelectedItem();
            if (chosen != null) rate.setText(String.format(Locale.ROOT, "%.2f", chosen.nightlyRate()));
        });

        JPanel form = form("Room number", number, "Room type", type, "Capacity", capacity, "Rate / night ($)", rate);
        if (JOptionPane.showConfirmDialog(null, form, existing == null ? "Add room" : "Edit room", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        safely(() -> {
            double nightlyRate = parseRate(rate.getText());
            if (existing == null) service.addRoom(number.getText(), (RoomType) type.getSelectedItem(), (Integer) capacity.getValue(), nightlyRate);
            else service.updateRoom(existing.getNumber(), (RoomType) type.getSelectedItem(), (Integer) capacity.getValue(), nightlyRate);
            refresh();
        });
    }

    private void changeRoomRate(Room room) {
        JTextField rate = new JTextField(String.format(Locale.ROOT, "%.2f", room.getNightlyRate()));
        JPanel form = form("Room", new JLabel(room.toString()), "New rate / night ($)", rate);
        if (JOptionPane.showConfirmDialog(null, form, "Change rate per night", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        safely(() -> {
            service.updateRoomRate(room.getNumber(), parseRate(rate.getText()));
            refresh();
        });
    }

    private static double parseRate(String text) {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid numeric rate per night.");
        }
    }

    private void guestForm(Guest existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.getName());
        JTextField email = new JTextField(existing == null ? "" : existing.getEmail());
        JTextField phone = new JTextField(existing == null ? "" : existing.getPhone());
        JPanel form = form("Full name", name, "Email", email, "Phone", phone);
        String heading = existing == null ? "Add guest" : "Edit guest " + existing.getGuestId();
        if (JOptionPane.showConfirmDialog(null, form, heading, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        safely(() -> {
            if (existing == null) service.addGuest(name.getText(), email.getText(), phone.getText());
            else service.updateGuest(existing.getGuestId(), name.getText(), email.getText(), phone.getText());
            refresh();
        });
    }

    private void reservationForm(Reservation existing, Guest preselectedGuest) {
        ArrayList<Room> selectableRooms = new ArrayList<>();
        for (Room r : service.getRooms()) {
            if (r.isActive() || (existing != null && existing.getRoom() == r)) selectableRooms.add(r);
        }
        if (selectableRooms.isEmpty()) { info("Add or activate a room before creating a reservation."); return; }

        JComboBox<Room> room = new JComboBox<>(selectableRooms.toArray(Room[]::new));
        JComboBox<Object> guestPicker = buildGuestPicker(existing == null ? preselectedGuest : existing.getGuest());
        JTextField name = new JTextField();
        JTextField email = new JTextField();
        JTextField phone = new JTextField();
        JTextField start = new JTextField(existing == null ? LocalDate.now().toString() : existing.getCheckIn().toString());
        JTextField end = new JTextField(existing == null ? LocalDate.now().plusDays(1).toString() : existing.getCheckOut().toString());
        JSpinner guests = new JSpinner(new SpinnerNumberModel(existing == null ? 1 : existing.getGuestCount(), 1, 10, 1));

        guestPicker.addActionListener(e -> fillGuestFields(guestPicker.getSelectedItem(), name, email, phone));
        fillGuestFields(guestPicker.getSelectedItem(), name, email, phone);
        if (existing != null) room.setSelectedItem(existing.getRoom());

        JPanel form = form(
            "Room", room,
            "Existing guest", guestPicker,
            "Guest name", name,
            "Email", email,
            "Phone", phone,
            "Check-in (YYYY-MM-DD)", start,
            "Check-out (YYYY-MM-DD)", end,
            "Guests", guests
        );
        String heading = existing == null ? "New reservation" : "Edit reservation " + existing.getId();
        if (JOptionPane.showConfirmDialog(null, form, heading, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        safely(() -> {
            Room selected = (Room) room.getSelectedItem();
            if (selected == null) throw new IllegalArgumentException("Choose a room.");
            LocalDate checkIn = LocalDate.parse(start.getText().trim());
            LocalDate checkOut = LocalDate.parse(end.getText().trim());
            if (existing == null) service.createReservation(selected.getNumber(), name.getText(), email.getText(), phone.getText(), checkIn, checkOut, (Integer) guests.getValue());
            else service.updateReservation(existing.getId(), selected.getNumber(), name.getText(), email.getText(), phone.getText(), checkIn, checkOut, (Integer) guests.getValue());
            refresh();
        });
    }

    private JComboBox<Object> buildGuestPicker(Guest preselected) {
        ArrayList<Object> options = new ArrayList<>();
        options.add("New / custom guest");
        options.addAll(service.getGuests());
        JComboBox<Object> picker = new JComboBox<>(options.toArray());
        if (preselected != null) picker.setSelectedItem(preselected);
        return picker;
    }

    private static void fillGuestFields(Object selected, JTextField name, JTextField email, JTextField phone) {
        if (selected instanceof Guest g) {
            name.setText(g.getName());
            email.setText(g.getEmail());
            phone.setText(g.getPhone());
        } else {
            name.setText("");
            email.setText("");
            phone.setText("");
        }
    }

    private RoomType[] roomTypes() { return new RoomType[]{new StandardRoomType(), new DeluxeRoomType(), new SuiteRoomType()}; }

    private void applyRoomFilter(String query, String selectedType) {
        ArrayList<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>();
        String term = query.trim();
        if (!term.isEmpty()) filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(term), 0));
        if (!"All types".equals(selectedType)) filters.add(RowFilter.regexFilter("^" + Pattern.quote(selectedType) + "$", 1));
        roomSorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    private void applyReservationFilter(String query, String selectedStatus) {
        ArrayList<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>();
        String term = query.trim();
        if (!term.isEmpty()) filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(term)));
        if (!"All statuses".equals(selectedStatus)) filters.add(RowFilter.regexFilter("^" + Pattern.quote(selectedStatus) + "$", 7));
        reservationSorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    private void applyGuestFilter(String query) {
        String term = query.trim();
        guestSorter.setRowFilter(term.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(term)));
    }

    private void withSelectedRoom(java.util.function.Consumer<Room> action) {
        int view = roomTable.getSelectedRow();
        if (view < 0) { info("Select a room first."); return; }
        String roomNumber = String.valueOf(roomModel.getValueAt(roomTable.convertRowIndexToModel(view), 0));
        safely(() -> action.accept(service.findRequiredRoom(roomNumber)));
    }

    private void withSelectedReservation(java.util.function.Consumer<Reservation> action) {
        int view = reservationTable.getSelectedRow();
        if (view < 0) { info("Select a reservation first."); return; }
        String reservationId = String.valueOf(reservationModel.getValueAt(reservationTable.convertRowIndexToModel(view), 0));
        safely(() -> action.accept(service.findReservationById(reservationId)));
    }

    private void withSelectedGuest(java.util.function.Consumer<Guest> action) {
        int view = guestTable.getSelectedRow();
        if (view < 0) { info("Select a guest first."); return; }
        String guestId = String.valueOf(guestModel.getValueAt(guestTable.convertRowIndexToModel(view), 0));
        safely(() -> action.accept(service.findGuestById(guestId)));
    }

    private void showInvoice(Reservation r) {
        String text = String.format(Locale.ROOT,
            "Reservation ID: %s\nStatus: %s\n\nGuest: %s (%s)\nEmail: %s\nPhone: %s\n\nRoom: %s\nGuests: %d\nCheck-in: %s\nCheck-out: %s\nNights: %d\nNightly rate: $%.2f\nTotal amount: $%.2f",
            r.getId(), r.getStatus(), r.getGuest().getName(), r.getGuest().getGuestId(),
            r.getGuest().getEmail(), r.getGuest().getPhone(), r.getRoom(), r.getGuestCount(),
            r.getCheckIn(), r.getCheckOut(), r.getNights(), r.getRoom().getNightlyRate(), r.getTotal());
        info(text);
    }

    private void showRoomBookings(Room room) {
        ArrayList<Reservation> list = service.getReservationsForRoom(room.getNumber());
        if (list.isEmpty()) { info("No reservations found for " + room + "."); return; }
        ArrayList<String> lines = new ArrayList<>();
        for (Reservation r : list) {
            lines.add(String.format(Locale.ROOT, "%s | %s | %s to %s | %s | $%.2f",
                r.getId(), r.getGuest().getName(), r.getCheckIn(), r.getCheckOut(), r.getStatus(), r.getTotal()));
        }
        info("Bookings for " + room + ":\n\n" + String.join("\n", lines));
    }

    private void showGuestBookings(Guest guest) {
        ArrayList<Reservation> list = service.getReservationsForGuest(guest.getGuestId());
        if (list.isEmpty()) { info("No reservations found for " + guest.getName() + "."); return; }
        ArrayList<String> lines = new ArrayList<>();
        for (Reservation r : list) {
            lines.add(String.format(Locale.ROOT, "%s | Room %s | %s to %s | %s | $%.2f",
                r.getId(), r.getRoom().getNumber(), r.getCheckIn(), r.getCheckOut(), r.getStatus(), r.getTotal()));
        }
        info("Bookings for " + guest.getName() + ":\n\n" + String.join("\n", lines));
    }

    private void showTodaysCheckIns() {
        ArrayList<Reservation> due = service.getTodaysCheckIns();
        if (due.isEmpty()) { info("No confirmed check-ins scheduled for today (" + LocalDate.now() + ")."); return; }
        ArrayList<String> lines = new ArrayList<>();
        for (Reservation r : due) {
            lines.add(r.getId() + " | " + r.getGuest().getName() + " | Room " + r.getRoom().getNumber() + " (" + r.getGuestCount() + " guest(s))");
        }
        info("Today's check-ins (" + LocalDate.now() + "):\n\n" + String.join("\n", lines));
    }

    private void showAvailableToday() {
        LocalDate today = LocalDate.now();
        ArrayList<Room> found = service.findAvailableRooms(today, today.plusDays(1), 1);
        if (found.isEmpty()) { info("No rooms are available tonight."); return; }
        ArrayList<String> lines = new ArrayList<>();
        for (Room r : found) lines.add(r + " - capacity " + r.getCapacity() + String.format(Locale.ROOT, " ($%.2f/night)", r.getNightlyRate()));
        info("Available tonight (" + today + " to " + today.plusDays(1) + "):\n\n" + String.join("\n", lines));
    }

    private void availabilitySearch() {
        JTextField start = new JTextField(LocalDate.now().toString());
        JTextField end = new JTextField(LocalDate.now().plusDays(1).toString());
        JSpinner guests = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
        JPanel form = form("Check-in (YYYY-MM-DD)", start, "Check-out (YYYY-MM-DD)", end, "Guests", guests);
        if (JOptionPane.showConfirmDialog(null, form, "Find available rooms", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        safely(() -> {
            ArrayList<Room> found = service.findAvailableRooms(LocalDate.parse(start.getText().trim()),
                LocalDate.parse(end.getText().trim()), (Integer) guests.getValue());
            if (found.isEmpty()) { info("No rooms are available for those dates."); return; }
            ArrayList<String> lines = new ArrayList<>();
            for (Room r : found) lines.add(r.toString());
            info("Available rooms:\n" + String.join("\n", lines));
        });
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("reservations.csv"));
        if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return;
        safely(() -> {
            ArrayList<String> lines = new ArrayList<>();
            lines.add("Reservation ID,Guest,Email,Phone,Room,Guests,Check-in,Check-out,Nights,Status,Total");
            for (Reservation r : service.getReservations()) {
                lines.add(String.join(",", csv(r.getId()), csv(r.getGuest().getName()), csv(r.getGuest().getEmail()),
                    csv(r.getGuest().getPhone()), csv(r.getRoom().getNumber()), String.valueOf(r.getGuestCount()),
                    r.getCheckIn().toString(), r.getCheckOut().toString(), String.valueOf(r.getNights()),
                    r.getStatus().name(), String.format(Locale.ROOT, "%.2f", r.getTotal())));
            }
            try { Files.write(chooser.getSelectedFile().toPath(), lines); }
            catch (IOException e) { throw new IllegalArgumentException("Could not save the CSV file: " + e.getMessage()); }
            info("Reservation report saved.");
        });
    }

    private String csv(String value) { return "\"" + value.replace("\"", "\"\"") + "\""; }

    private JPanel form(Object... labelsAndFields) {
        JPanel p = new JPanel(new GridLayout(labelsAndFields.length / 2, 2, 8, 8));
        for (int i = 0; i < labelsAndFields.length; i += 2) {
            p.add(new JLabel(String.valueOf(labelsAndFields[i])));
            p.add((Component) labelsAndFields[i + 1]);
        }
        return p;
    }

    private static JPanel buttonRow(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        for (Component c : components) row.add(c);
        return row;
    }

    private static void onTextChange(JTextField field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { action.run(); }
            public void removeUpdate(DocumentEvent e) { action.run(); }
            public void changedUpdate(DocumentEvent e) { action.run(); }
        });
    }

    private JButton button(String label, Runnable action) {
        JButton b = new JButton(label);
        b.addActionListener(e -> action.run());
        return b;
    }

    private void safely(Runnable action) {
        try { action.run(); }
        catch (DateTimeParseException e) { error("Use dates in YYYY-MM-DD format."); }
        catch (IllegalArgumentException e) { error(e.getMessage()); }
        catch (RuntimeException e) { error("The operation could not be completed. Please check the entered values."); }
    }

    private void refresh() {
        roomModel.setRowCount(0);
        for (Room r : service.getRooms()) {
            roomModel.addRow(new Object[]{
                r.getNumber(), r.getType().label(), r.getCapacity(),
                String.format(Locale.ROOT, "%.2f", r.getNightlyRate()),
                r.isActive() ? "Active" : "Maintenance"
            });
        }

        reservationModel.setRowCount(0);
        for (Reservation r : service.getReservations()) {
            reservationModel.addRow(new Object[]{
                r.getId(), r.getGuest().getName(), r.getRoom().getNumber(),
                r.getGuestCount(), r.getCheckIn(), r.getCheckOut(),
                r.getNights(), r.getStatus(), String.format(Locale.ROOT, "%.2f", r.getTotal())
            });
        }

        guestModel.setRowCount(0);
        for (Guest g : service.getGuests()) {
            int bookings = service.getReservationsForGuest(g.getGuestId()).size();
            guestModel.addRow(new Object[]{g.getGuestId(), g.getName(), g.getEmail(), g.getPhone(), bookings});
        }

        dashboard.setText(String.format(Locale.ROOT,
            "<html><h2>Front Desk Overview</h2>"
                + "Rooms: %d total (%d active) &nbsp;&nbsp;|&nbsp;&nbsp; Registered guests: %d<br><br>"
                + "Confirmed: %d &nbsp;&nbsp;|&nbsp;&nbsp; Checked in: %d &nbsp;&nbsp;|&nbsp;&nbsp; Checked out: %d &nbsp;&nbsp;|&nbsp;&nbsp; Cancelled: %d<br><br>"
                + "Projected / active revenue: <b>$%.2f</b></html>",
            service.countRooms(), service.countActiveRooms(), service.countGuests(),
            service.countReservations(Reservation.Status.CONFIRMED),
            service.countReservations(Reservation.Status.CHECKED_IN),
            service.countReservations(Reservation.Status.CHECKED_OUT),
            service.countReservations(Reservation.Status.CANCELLED),
            service.calculateTotalRevenue()));

        ArrayList<String> entries = service.getActivityLog();
        activityArea.setText(String.join("\n", entries));
        activityArea.setCaretPosition(activityArea.getDocument().getLength());
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private static void info(String message) { JOptionPane.showMessageDialog(null, message, "StayEase", JOptionPane.INFORMATION_MESSAGE); }
    private static void error(String message) { JOptionPane.showMessageDialog(null, message, "Please check", JOptionPane.ERROR_MESSAGE); }
}
