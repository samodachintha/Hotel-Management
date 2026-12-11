package lk.stayease;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeParseException;

/** Simple shared Swing helper methods for panels. */
public final class UiHelper {
    private UiHelper() {}

    public static JButton button(String label, Runnable action) {
        JButton b = new JButton(label);
        b.addActionListener(e -> action.run());
        return b;
    }

    public static JPanel buttonRow(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        for (Component c : components) row.add(c);
        return row;
    }

    public static JPanel form(Object... labelsAndFields) {
        JPanel panel = new JPanel(new GridLayout(labelsAndFields.length / 2, 2, 8, 8));
        for (int i = 0; i < labelsAndFields.length; i += 2) {
            panel.add(new JLabel(String.valueOf(labelsAndFields[i])));
            panel.add((Component) labelsAndFields[i + 1]);
        }
        return panel;
    }

    public static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
    }

    public static void safely(Runnable action) {
        try {
            action.run();
        } catch (DateTimeParseException e) {
            error("Use dates in YYYY-MM-DD format.");
        } catch (IllegalArgumentException e) {
            error(e.getMessage());
        } catch (RuntimeException e) {
            error("Operation failed. Please check the entered values.");
        }
    }

    public static void info(String message) {
        JOptionPane.showMessageDialog(null, message, "StayEase", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(String message) {
        JOptionPane.showMessageDialog(null, message, "Please check", JOptionPane.ERROR_MESSAGE);
    }
}
