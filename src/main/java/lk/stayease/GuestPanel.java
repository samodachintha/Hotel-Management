package lk.stayease;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/** Guests tab: search, add, edit, and remove guests. */
public final class GuestPanel extends JPanel {
    private final HotelService service;
    private final Runnable onChange;
    private final DefaultTableModel model = UiHelper.tableModel("Guest ID", "Name", "Email", "Phone");
    private final JTable table = new JTable(model);
    private final JTextField searchField = new JTextField(16);

    public GuestPanel(HotelService service, Runnable onChange) {
        super(new BorderLayout(8, 8));
        this.service = service;
        this.onChange = onChange;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel top = UiHelper.buttonRow(
            new JLabel("Search guest:"), searchField,
            UiHelper.button("Search", this::refresh),
            UiHelper.button("Reset", () -> { searchField.setText(""); refresh(); })
        );
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel buttons = UiHelper.buttonRow(
            UiHelper.button("Add guest", () -> guestForm(null)),
            UiHelper.button("Edit selected", this::editSelected),
            UiHelper.button("Remove selected", this::removeSelected)
        );
        add(buttons, BorderLayout.SOUTH);
    }

    public void refresh() {
        model.setRowCount(0);
        for (Guest g : service.searchGuests(searchField.getText())) {
            model.addRow(new Object[]{g.getGuestId(), g.getName(), g.getEmail(), g.getPhone()});
        }
    }

    private Guest selectedGuest() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiHelper.info("Select a guest first.");
            return null;
        }
        String guestId = String.valueOf(model.getValueAt(row, 0));
        return service.findGuestById(guestId);
    }

    private void editSelected() {
        Guest guest = selectedGuest();
        if (guest != null) guestForm(guest);
    }

    private void removeSelected() {
        Guest guest = selectedGuest();
        if (guest == null) return;
        UiHelper.safely(() -> {
            service.removeGuest(guest.getGuestId());
            onChange.run();
        });
    }

    private void guestForm(Guest existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.getName());
        JTextField email = new JTextField(existing == null ? "" : existing.getEmail());
        JTextField phone = new JTextField(existing == null ? "" : existing.getPhone());
        JPanel form = UiHelper.form("Full name", name, "Email", email, "Phone", phone);
        String heading = existing == null ? "Add guest" : "Edit guest " + existing.getGuestId();
        if (JOptionPane.showConfirmDialog(null, form, heading, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        UiHelper.safely(() -> {
            if (existing == null) service.addGuest(name.getText(), email.getText(), phone.getText());
            else service.updateGuest(existing.getGuestId(), name.getText(), email.getText(), phone.getText());
            onChange.run();
        });
    }
}
