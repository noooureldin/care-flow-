package com.careflow.gui.screens;

import com.careflow.dto.AppointmentView;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.PatientHistory;
import com.careflow.gui.components.Badge;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.Tone;
import com.careflow.gui.support.Formats;
import com.careflow.gui.theme.Theme;
import com.careflow.model.Consultation;
import com.careflow.model.Patient;
import com.careflow.util.Money;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;

/** The patient file as a stack of small cards: who they are, allergies, visits, diagnoses and invoices. */
final class PatientFile extends JPanel {

    PatientFile() {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    }

    void show(Optional<Patient> selection, Optional<PatientHistory> history, String currency) {
        removeAll();
        if (selection.isEmpty()) {
            JLabel hint = Fields.muted("Select a patient to see their file.");
            hint.setAlignmentX(0f);
            add(hint);
            refresh();
            return;
        }
        Patient p = selection.get();
        add(identity(p));
        add(Box.createVerticalStrut(12));
        add(facts(p));
        add(Box.createVerticalStrut(12));
        add(allergies(p));
        history.ifPresent(h -> {
            add(Box.createVerticalStrut(14));
            add(section("Recent visits"));
            if (h.appointments().isEmpty()) {
                add(note("No appointments yet."));
            }
            for (AppointmentView v : h.appointments().stream().limit(5).toList()) {
                add(row(Formats.date(v.appointment().date()) + "  •  " + v.doctorName(),
                        new Badge(v.appointment().status().label(), Formats.tone(v.appointment().status()))));
            }
            add(Box.createVerticalStrut(14));
            add(section("Diagnoses"));
            boolean any = false;
            for (Consultation c : h.consultations()) {
                if (c.diagnosis() != null && !c.diagnosis().isBlank()) {
                    any = true;
                    add(row(Formats.date(c.startedAt().toLocalDate()) + "  •  " + c.diagnosis(), null));
                }
            }
            if (!any) {
                add(note("None recorded."));
            }
            add(Box.createVerticalStrut(14));
            add(section("Invoices"));
            if (h.invoices().isEmpty()) {
                add(note("No invoices."));
            }
            for (InvoiceView i : h.invoices()) {
                add(row(i.invoice().id() + "  •  " + Money.format(i.totals().total(), currency),
                        new Badge(i.totals().status().label(), Formats.tone(i.totals().status()))));
            }
        });
        add(Box.createVerticalGlue());
        refresh();
    }

    private void refresh() {
        revalidate();
        repaint();
    }

    private static JPanel identity(Patient p) {
        JPanel box = new JPanel(new BorderLayout(14, 0));
        box.setOpaque(false);
        box.setAlignmentX(0f);
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        box.add(new Avatar(initials(p.fullName())), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = Fields.heading(p.fullName());
        JLabel sub = Fields.muted(p.id() + "  •  " + age(p) + " years");
        text.add(Box.createVerticalGlue());
        text.add(name);
        text.add(sub);
        text.add(Box.createVerticalGlue());
        box.add(text, BorderLayout.CENTER);
        JPanel east = new JPanel(new java.awt.GridBagLayout());
        east.setOpaque(false);
        east.add(new Badge(p.active() ? "Active" : "Inactive", p.active() ? Tone.SUCCESS : Tone.NEUTRAL));
        box.add(east, BorderLayout.EAST);
        return box;
    }

    private static JPanel facts(Patient p) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(0f);
        panel.setBackground(Theme.FIELD);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
        panel.add(fact("Born", Formats.date(p.dateOfBirth())));
        panel.add(fact("Phone", p.phone()));
        panel.add(fact("Address", p.address().isBlank() ? "-" : p.address()));
        panel.add(fact("Emergency", p.emergencyContactName() + ", " + p.emergencyContactPhone()));
        return new Rounded(panel);
    }

    private static JPanel allergies(Patient p) {
        boolean any = !p.allergies().isBlank();
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setAlignmentX(0f);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        JLabel label = new JLabel(any ? "Allergies: " + p.allergies() : "No allergies recorded");
        label.setFont(Theme.BOLD);
        label.setForeground(any ? Theme.DANGER : Theme.MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        panel.add(label);
        return new Rounded(panel, any ? Theme.DANGER_SOFT : Theme.FIELD);
    }

    static JLabel section(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.BOLD);
        label.setForeground(Theme.HEADLINE);
        label.setAlignmentX(0f);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return label;
    }

    static JLabel note(String text) {
        JLabel label = Fields.muted(text);
        label.setAlignmentX(0f);
        return label;
    }

    static JPanel fact(String key, String value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setAlignmentX(0f);
        row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        JLabel k = new JLabel(key);
        k.setFont(Theme.SMALL);
        k.setForeground(Theme.MUTED);
        k.setPreferredSize(new Dimension(76, 18));
        JLabel v = new JLabel(value);
        v.setFont(Theme.BODY);
        v.setForeground(Theme.TEXT);
        row.add(k, BorderLayout.WEST);
        row.add(v, BorderLayout.CENTER);
        return row;
    }

    static JPanel row(String text, JComponent trailing) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(0f);
        row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JLabel label = new JLabel(text);
        label.setFont(Theme.BODY);
        label.setForeground(Theme.TEXT);
        row.add(label, BorderLayout.CENTER);
        if (trailing != null) {
            row.add(trailing, BorderLayout.EAST);
        }
        return row;
    }

    private static String age(Patient p) {
        return String.valueOf(Period.between(p.dateOfBirth(), LocalDate.now()).getYears());
    }

    static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        return (first + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "")).toUpperCase();
    }

    /** Wraps a panel in a rounded filled background. */
    static final class Rounded extends JPanel {
        private final Color fill;

        Rounded(JComponent inner) {
            this(inner, Theme.FIELD);
        }

        Rounded(JComponent inner, Color fill) {
            super(new BorderLayout());
            this.fill = fill;
            setOpaque(false);
            setAlignmentX(0f);
            inner.setOpaque(false);
            add(inner);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, inner.getMaximumSize().height));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** A round badge with the patient's initials. */
    static final class Avatar extends JComponent {
        private final String initials;

        Avatar(String initials) {
            this.initials = initials;
            setPreferredSize(new Dimension(52, 52));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(Theme.ACCENT_SOFT);
            g2.fillOval(0, 4, 48, 48);
            g2.setColor(Theme.ACCENT);
            g2.setFont(Theme.HEADING.deriveFont(16f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initials, (48 - fm.stringWidth(initials)) / 2, 4 + (48 - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
