package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/** A read-only styled table of rows of type T, with badge cells, zebra rows and selection callbacks. */
public class DataTable<T> {

    public record Column<R>(String title, Function<R, Object> value, int width) {
    }

    private final List<Column<T>> columns = new ArrayList<>();
    private final List<T> rows = new ArrayList<>();
    private final JTable table;
    private final JScrollPane scroll;
    private final AbstractTableModel model;
    private Consumer<Optional<T>> selectionListener = row -> { };
    private Consumer<T> doubleClickListener = row -> { };

    @SafeVarargs
    public DataTable(Column<T>... definition) {
        columns.addAll(List.of(definition));
        model = new AbstractTableModel() {
            @Override public int getRowCount() { return rows.size(); }
            @Override public int getColumnCount() { return columns.size(); }
            @Override public String getColumnName(int c) { return columns.get(c).title(); }
            @Override public Object getValueAt(int r, int c) { return columns.get(c).value().apply(rows.get(r)); }
        };
        table = new JTable(model);
        table.setRowHeight(48);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(Theme.SELECTION);
        table.setSelectionForeground(Theme.TEXT);
        table.setFont(Theme.BODY);
        table.setFocusable(false);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        for (int i = 0; i < columns.size(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(columns.get(i).width());
        }
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 40));
        header.setDefaultRenderer(new HeaderRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectionListener.accept(selected());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    selected().ifPresent(row -> doubleClickListener.accept(row));
                }
            }
        });
        scroll = new JScrollPane(table);
        ModernScrollBarUI.apply(scroll);
    }

    public JComponent component() {
        return scroll;
    }

    public void setRows(List<T> newRows) {
        Optional<T> keep = selected();
        rows.clear();
        rows.addAll(newRows);
        model.fireTableDataChanged();
        keep.ifPresent(old -> {
            int index = rows.indexOf(old);
            if (index >= 0) {
                table.setRowSelectionInterval(index, index);
            }
        });
        if (keep.isPresent() && selected().isEmpty()) {
            selectionListener.accept(Optional.empty());
        }
    }

    public Optional<T> selected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= rows.size() ? Optional.empty() : Optional.of(rows.get(row));
    }

    public void onSelect(Consumer<Optional<T>> listener) {
        this.selectionListener = listener;
    }

    public void onDoubleClick(Consumer<T> listener) {
        this.doubleClickListener = listener;
    }

    public int size() {
        return rows.size();
    }

    private static final class HeaderRenderer implements TableCellRenderer {
        private final JLabel label = new JLabel();

        HeaderRenderer() {
            label.setOpaque(true);
            label.setBackground(Theme.SURFACE);
            label.setForeground(Theme.MUTED);
            label.setFont(Theme.SMALL_BOLD.deriveFont(12f));
            label.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                    javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 12, 0, 8)));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean s, boolean f, int r, int c) {
            label.setText(String.valueOf(value));
            return label;
        }
    }

    private static final class CellRenderer extends DefaultTableCellRenderer {
        private final PillCell pill = new PillCell();

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
            java.awt.Color bg = selected ? Theme.SELECTION : (row % 2 == 0 ? Theme.SURFACE : Theme.ROW_ALT);
            if (value instanceof Chip chip) {
                pill.configure(chip, bg);
                return pill;
            }
            JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, selected, focus, row, col);
            label.setBackground(bg);
            label.setForeground(Theme.TEXT);
            label.setBorder(new EmptyBorder(0, 12, 0, 8));
            label.setHorizontalAlignment(SwingConstants.LEFT);
            return label;
        }
    }

    private static final class PillCell extends JComponent {
        private Chip chip;
        private java.awt.Color background;

        void configure(Chip newChip, java.awt.Color newBackground) {
            this.chip = newChip;
            this.background = newBackground;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(background);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setFont(Theme.SMALL_BOLD);
            FontMetrics fm = g2.getFontMetrics();
            int w = Badge.widthOf(fm, chip.text());
            Badge.paintPill(g2, chip.text(), chip.tone(), 12, (getHeight() - 22) / 2, w, 22);
            g2.dispose();
        }
    }

}
