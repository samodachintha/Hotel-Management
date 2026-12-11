package lk.stayease;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Locale;

/** Rooms tab: add, edit, change nightly rate, toggle status, and remove rooms. */
public final class RoomPanel extends JPanel {
    private final HotelService service;
    private final Runnable onChange;
    private final DefaultTableModel model = UiHelper.tableModel("Number", "Type", "Capacity", "Rate / night", "Status");
    private final JTable table = new JTable(model);

    public RoomPanel(HotelService service, Runnable onChange) {
        super(new BorderLayout(8, 8));
        this.service = service;
        this.onChange = onChange;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel buttons = UiHelper.buttonRow(
            UiHelper.button("Add room", () -> roomForm(null)),
            UiHelper.button("Edit selected", this::editSelected),
            UiHelper.button("Change rate", this::changeRate),
            UiHelper.button("Toggle status", this::toggleStatus),
            UiHelper.button("Remove selected", this::removeSelected)
        );
        add(buttons, BorderLayout.SOUTH);
    }

    public void refresh() {
        model.setRowCount(0);
        for (Room r : service.getRooms()) {
            model.addRow(new Object[]{
                r.getNumber(),
                r.getType().label(),
                r.getCapacity(),
                String.format(Locale.ROOT, "%.2f", r.getNightlyRate()),
                r.isActive() ? "Active" : "Maintenance"
            });
        }
    }

    private Room selectedRoom() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiHelper.info("Select a room first.");
            return null;
        }
        String number = String.valueOf(model.getValueAt(row, 0));
        return service.findRoomByNumber(number);
    }

    private void editSelected() {
        Room room = selectedRoom();
        if (room != null) roomForm(room);
    }

    private void changeRate() {
        Room room = selectedRoom();
        if (room == null) return;
        JTextField rateField = new JTextField(String.format(Locale.ROOT, "%.2f", room.getNightlyRate()));
        JPanel form = UiHelper.form("Room", new JLabel(room.toString()), "New rate / night ($)", rateField);
        if (JOptionPane.showConfirmDialog(null, form, "Change rate per night", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        UiHelper.safely(() -> {
            service.updateRoomRate(room.getNumber(), parseRate(rateField.getText()));
            onChange.run();
        });
    }

    private void toggleStatus() {
        Room room = selectedRoom();
        if (room == null) return;
        UiHelper.safely(() -> {
            service.toggleRoomActive(room.getNumber());
            onChange.run();
        });
    }

    private void removeSelected() {
        Room room = selectedRoom();
        if (room == null) return;
        UiHelper.safely(() -> {
            service.removeRoom(room.getNumber());
            onChange.run();
        });
    }

    private void roomForm(Room existing) {
        JTextField number = new JTextField(existing == null ? "" : existing.getNumber());
        number.setEditable(existing == null);
        RoomType[] types = {new StandardRoomType(), new DeluxeRoomType(), new SuiteRoomType()};
        JComboBox<RoomType> type = new JComboBox<>(types);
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

        JPanel form = UiHelper.form("Room number", number, "Room type", type, "Capacity", capacity, "Rate / night ($)", rate);
        if (JOptionPane.showConfirmDialog(null, form, existing == null ? "Add room" : "Edit room", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        UiHelper.safely(() -> {
            double nightlyRate = parseRate(rate.getText());
            if (existing == null) service.addRoom(number.getText(), (RoomType) type.getSelectedItem(), (Integer) capacity.getValue(), nightlyRate);
            else service.updateRoom(existing.getNumber(), (RoomType) type.getSelectedItem(), (Integer) capacity.getValue(), nightlyRate);
            onChange.run();
        });
    }

    private static double parseRate(String text) {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid number for rate per night.");
        }
    }
}
