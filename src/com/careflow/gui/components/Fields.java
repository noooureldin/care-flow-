package com.careflow.gui.components;

import com.careflow.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.function.Function;

/** Factory for consistently styled inputs and the label-above-field layout used by all forms. */
public final class Fields {

    private Fields() {
    }

    private static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.FIELD_BORDER, 1, true), new EmptyBorder(9, 12, 9, 12));
    }

    private static void paintFilled(java.awt.Graphics g, JComponent c) {
        java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(c.isEnabled() ? Theme.FIELD : new java.awt.Color(0xEEF2F7));
        g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12);
        g2.dispose();
    }

    public static JTextField text(int columns) {
        JTextField field = new JTextField(columns) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                paintFilled(g, this);
                super.paintComponent(g);
            }
        };
        field.setOpaque(false);
        field.setFont(Theme.BODY);
        field.setForeground(Theme.TEXT);
        field.setBorder(inputBorder());
        return field;
    }

    /** A text field with a magnifier at the left and a grey hint while it is empty, so it reads as a search box. */
    public static JTextField search(String hint, int columns) {
        JTextField field = new JTextField(columns) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                paintFilled(g, this);
                super.paintComponent(g);
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                Theme.smooth(g2);
                Icons.paint(g2, Icons.Name.SEARCH, 12, (getHeight() - 17) / 2, 17, Theme.MUTED, 1.8f);
                if (getText().isEmpty()) {
                    g2.setColor(new java.awt.Color(0x8FA0B5));
                    g2.setFont(getFont());
                    java.awt.FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                }
                g2.dispose();
            }
        };
        field.setOpaque(false);
        field.setFont(Theme.BODY);
        field.setForeground(Theme.TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.FIELD_BORDER, 1, true), new EmptyBorder(9, 38, 9, 12)));
        return field;
    }

    public static JPasswordField password(int columns) {
        JPasswordField field = new JPasswordField(columns) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                paintFilled(g, this);
                super.paintComponent(g);
            }
        };
        field.setOpaque(false);
        field.setFont(Theme.BODY);
        field.setBorder(inputBorder());
        return field;
    }

    /** A password field with an eye at its right end; clicking the eye shows or hides the typed characters. */
    public static JPasswordField revealablePassword(int columns) {
        final boolean[] shown = {false};
        JPasswordField field = new JPasswordField(columns) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                paintFilled(g, this);
                super.paintComponent(g);
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                Theme.smooth(g2);
                Icons.paint(g2, shown[0] ? Icons.Name.EYE_OFF : Icons.Name.EYE, getWidth() - 34, (getHeight() - 20) / 2, 20,
                        shown[0] ? Theme.PRIMARY : Theme.MUTED, 1.7f);
                g2.dispose();
            }
        };
        char hidden = field.getEchoChar();
        field.setOpaque(false);
        field.setFont(Theme.BODY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.FIELD_BORDER, 1, true), new EmptyBorder(9, 12, 9, 44)));
        field.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                field.setCursor(java.awt.Cursor.getPredefinedCursor(e.getX() > field.getWidth() - 44
                        ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.TEXT_CURSOR));
            }
        });
        field.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getX() > field.getWidth() - 44) {
                    shown[0] = !shown[0];
                    field.setEchoChar(shown[0] ? (char) 0 : hidden);
                    field.repaint();
                }
            }
        });
        return field;
    }

    public static JScrollPane area(int rows, int columns) {
        JTextArea area = new JTextArea(rows, columns);
        area.setFont(Theme.BODY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(6, 8, 6, 8));
        area.setBackground(Theme.FIELD);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.FIELD_BORDER, 1, true));
        return scroll;
    }

    public static <T> JComboBox<T> combo(List<T> items, Function<T, String> label) {
        return combo(items, label, "");
    }

    /** A combo box whose null entry is shown as {@code nullLabel} (for example "All doctors"). */
    public static <T> JComboBox<T> combo(List<T> items, Function<T, String> label, String nullLabel) {
        JComboBox<T> box = new JComboBox<>(new java.util.Vector<>(items));
        box.setFont(Theme.BODY);
        box.setBackground(Theme.SURFACE);
        box.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                                                                   boolean selected, boolean focus) {
                @SuppressWarnings("unchecked")
                String shown = value == null ? nullLabel : label.apply((T) value);
                JLabel l = (JLabel) super.getListCellRendererComponent(list, shown, index, selected, focus);
                l.setBorder(new EmptyBorder(5, 8, 5, 8));
                return l;
            }
        });
        box.setUI(new ModernComboBoxUI());
        box.setPreferredSize(new Dimension(Math.max(box.getPreferredSize().width, 160), 40));
        return box;
    }

    /** A caption above a field, for rows of fields laid out side by side. */
    public static JPanel labelled(String caption, JComponent field) {
        JPanel p = new JPanel(new java.awt.BorderLayout(0, 4));
        p.setOpaque(false);
        p.add(caption(caption), java.awt.BorderLayout.NORTH);
        p.add(field, java.awt.BorderLayout.CENTER);
        return p;
    }

    public static JLabel caption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.SMALL_BOLD.deriveFont(12f));
        label.setForeground(Theme.MUTED);
        return label;
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.TITLE);
        label.setForeground(Theme.HEADLINE);
        return label;
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.HEADING);
        label.setForeground(Theme.TEXT);
        return label;
    }

    public static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.SMALL);
        label.setForeground(Theme.MUTED);
        return label;
    }

    /** A vertical form: each field gets its caption above it. Two fields can share a row. */
    public static final class Form extends JPanel {
        private int row;

        public Form() {
            super(new GridBagLayout());
            setOpaque(false);
        }

        public Form add(String caption, JComponent field) {
            return addPair(caption, field, null, null);
        }

        public Form addPair(String captionA, JComponent a, String captionB, JComponent b) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = row++;
            c.gridx = 0;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.WEST;
            c.insets = new Insets(0, 0, 0, b == null ? 0 : 8);
            if (b == null) {
                c.gridwidth = 2;
            }
            JPanel left = stack(captionA, a);
            add(left, c);
            if (b != null) {
                c.gridx = 1;
                c.insets = new Insets(0, 8, 0, 0);
                add(stack(captionB, b), c);
            }
            return this;
        }

        private static JPanel stack(String caption, JComponent field) {
            JPanel p = new JPanel();
            p.setOpaque(false);
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
            JLabel l = caption(caption);
            l.setAlignmentX(0f);
            field.setAlignmentX(0f);
            p.add(l);
            p.add(javax.swing.Box.createVerticalStrut(4));
            p.add(field);
            p.add(javax.swing.Box.createVerticalStrut(12));
            return p;
        }
    }
}
