package com.careflow.gui.screens;

import com.careflow.app.Application;
import com.careflow.dto.AppointmentView;
import com.careflow.dto.DashboardStats;
import com.careflow.event.EventType;
import com.careflow.gui.components.BarChart;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.StatCard;
import com.careflow.gui.presenter.StockSeverity;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.Screen;
import com.careflow.gui.theme.Theme;
import com.careflow.model.ActivityEntry;
import com.careflow.model.Medication;
import com.careflow.util.Money;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

/** Today at a glance: key numbers, the week chart, today's schedule, activity and low stock. */
public class DashboardScreen extends Screen {

    private final StatCard patients = new StatCard("Patients Registered", Theme.INFO, com.careflow.gui.components.Icons.Name.PERSON);
    private final StatCard today = new StatCard("Appointments Today", Theme.ACCENT, com.careflow.gui.components.Icons.Name.CALENDAR);
    private final StatCard waiting = new StatCard("Waiting Queue", Theme.ORANGE, com.careflow.gui.components.Icons.Name.LIST);
    private final StatCard revenue = new StatCard("Revenue Today", Theme.PURPLE, com.careflow.gui.components.Icons.Name.DOLLAR);
    private final BarChart chart = new BarChart();
    private final DataTable<AppointmentView> schedule = new DataTable<>(
            new DataTable.Column<>("Time", v -> Formats.time(v.appointment().startTime()), 64),
            new DataTable.Column<>("Patient", AppointmentView::patientName, 150),
            new DataTable.Column<>("Doctor", AppointmentView::doctorName, 150),
            new DataTable.Column<>("Department", AppointmentView::departmentName, 110),
            new DataTable.Column<>("Status", v -> new Chip(v.appointment().status().label(),
                    Formats.tone(v.appointment().status())), 120));
    private final JPanel activity = new JPanel();
    private final JPanel lowStock = new JPanel();

    public DashboardScreen(Application app) {
        super(app, EventType.PATIENTS, EventType.APPOINTMENTS, EventType.QUEUE, EventType.BILLING,
                EventType.PHARMACY, EventType.CONSULTATIONS);
        JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
        stats.setOpaque(false);
        stats.add(patients);
        stats.add(today);
        stats.add(waiting);
        stats.add(revenue);

        Card chartCard = titled("Appointments this week", chart);
        chartCard.setPreferredSize(new Dimension(420, 250));
        Card scheduleCard = titled("Today's schedule", schedule.component());
        activity.setLayout(new BoxLayout(activity, BoxLayout.Y_AXIS));
        activity.setOpaque(false);
        lowStock.setLayout(new BoxLayout(lowStock, BoxLayout.Y_AXIS));
        lowStock.setOpaque(false);
        Card activityCard = titled("Recent activity", activityScroll());
        JScrollPane stockScroll = new JScrollPane(lowStock, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        com.careflow.gui.components.ModernScrollBarUI.apply(stockScroll);
        stockScroll.setBorder(null);
        stockScroll.setOpaque(false);
        stockScroll.getViewport().setOpaque(false);
        JPanel stockBody = new JPanel(new BorderLayout(0, 10));
        stockBody.setOpaque(false);
        stockBody.add(new StockLegend(), BorderLayout.NORTH);
        stockBody.add(stockScroll, BorderLayout.CENTER);
        Card stockCard = titled("Low stock  (share of reorder level)", stockBody);

        JPanel upper = new JPanel(new java.awt.GridBagLayout());
        upper.setOpaque(false);
        java.awt.GridBagConstraints gc = new java.awt.GridBagConstraints();
        gc.fill = java.awt.GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.weightx = 2;
        gc.insets = new java.awt.Insets(0, 0, 0, 16);
        upper.add(chartCard, gc);
        gc.weightx = 1.3;
        gc.insets = new java.awt.Insets(0, 0, 0, 0);
        upper.add(activityCard, gc);
        JPanel lower = new JPanel(new java.awt.GridBagLayout());
        lower.setOpaque(false);
        gc.weightx = 2.2;
        gc.insets = new java.awt.Insets(0, 0, 0, 16);
        lower.add(scheduleCard, gc);
        gc.weightx = 1;
        gc.insets = new java.awt.Insets(0, 0, 0, 0);
        lower.add(stockCard, gc);

        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.add(stats, BorderLayout.NORTH);
        JPanel rows = new JPanel(new GridLayout(2, 1, 0, 16));
        rows.setOpaque(false);
        rows.add(upper);
        rows.add(lower);
        body.add(rows, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private JScrollPane activityScroll() {
        JScrollPane pane = new JScrollPane(activity, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        com.careflow.gui.components.ModernScrollBarUI.apply(pane);
        pane.setBorder(null);
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        return pane;
    }

    private static Card titled(String title, java.awt.Component content) {
        Card card = new Card(new BorderLayout(0, 10), 16);
        card.add(Fields.heading(title), BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void reload() {
        hospital.dashboard().ifOk(this::show);
    }

    private void show(DashboardStats s) {
        String currency = hospital.currency();
        patients.show(String.valueOf(s.registeredPatients()), s.patientsToday() + " new today");
        today.show(String.valueOf(s.appointmentsToday()),
                s.completedToday() + " completed, " + s.cancelledToday() + " cancelled");
        waiting.show(String.valueOf(s.waitingInQueue()), "average wait " + s.averageWaitMinutes() + " min");
        revenue.show(Money.format(s.revenueToday(), currency), "this week " + Money.format(s.revenueThisWeek(), currency));
        chart.setBars(s.weekBars());
        schedule.setRows(s.todaysSchedule());

        activity.removeAll();
        int index = 0;
        for (ActivityEntry e : s.recentActivity()) {
            activity.add(new ActivityRow(e, index++ % 2 == 1));
        }
        lowStock.removeAll();
        if (s.lowStock().isEmpty()) {
            lowStock.add(Fields.muted("Every medication is above its reorder level."));
        }
        int n = 0;
        for (Medication m : s.lowStock()) {
            lowStock.add(new StockRow(m, n++ % 2 == 1));
        }
        activity.revalidate();
        activity.repaint();
        lowStock.revalidate();
        lowStock.repaint();
    }

    /** One feed line: a dot coloured by the kind of event, a bold title, the detail and the time. */
    private static final class ActivityRow extends JPanel {
        private final boolean shaded;

        ActivityRow(ActivityEntry e, boolean shaded) {
            super(new BorderLayout(12, 0));
            this.shaded = shaded;
            setOpaque(false);
            setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 12, 8, 20));
            setAlignmentX(0f);
            String message = e.message();
            int cut = message.indexOf(": ");
            String title = cut > 0 ? message.substring(0, cut) : message;
            String detail = cut > 0 ? message.substring(cut + 2) : "";
            java.awt.Color tone = toneOf(e.kind());
            javax.swing.JComponent dot = new javax.swing.JComponent() {
                @Override
                protected void paintComponent(java.awt.Graphics g) {
                    java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                    Theme.smooth(g2);
                    g2.setColor(tone);
                    g2.fillOval(0, 6, 10, 10);
                    g2.dispose();
                }
            };
            dot.setPreferredSize(new Dimension(12, 20));
            add(dot, BorderLayout.WEST);
            JPanel text = new JPanel(new BorderLayout(0, 2));
            text.setOpaque(false);
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            JLabel heading = new JLabel(title);
            heading.setFont(Theme.BOLD);
            heading.setForeground(Theme.HEADLINE);
            JLabel time = new JLabel(Formats.TIME.format(e.at()));
            time.setFont(Theme.SMALL);
            time.setForeground(Theme.MUTED);
            top.add(heading, BorderLayout.CENTER);
            top.add(time, BorderLayout.EAST);
            JLabel body = new JLabel(detail);
            body.setFont(Theme.SMALL);
            body.setForeground(Theme.MUTED);
            body.setToolTipText(detail);
            body.setPreferredSize(new Dimension(0, body.getPreferredSize().height));
            text.add(top, BorderLayout.NORTH);
            text.add(body, BorderLayout.CENTER);
            add(text, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            if (shaded) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setColor(Theme.ROW_ALT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
            }
            super.paintComponent(g);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        private static java.awt.Color toneOf(com.careflow.model.ActivityKind kind) {
            return switch (kind) {
                case PATIENT -> Theme.INFO;
                case APPOINTMENT -> Theme.ACCENT;
                case QUEUE -> Theme.ORANGE;
                case CONSULTATION -> Theme.SUCCESS;
                case PHARMACY -> Theme.PURPLE;
                case BILLING -> Theme.WARNING;
                case ADMIN -> Theme.MUTED;
            };
        }
    }

    private static java.awt.Color toneOf(StockSeverity severity) {
        return switch (severity) {
            case OUT_OF_STOCK -> Theme.DANGER;
            case CRITICAL -> Theme.ORANGE;
            case LOW -> new java.awt.Color(0xE3BF2E);
        };
    }

    /** What the three dot colours mean, with the share of the reorder level each stands for. */
    private static final class StockLegend extends javax.swing.JComponent {
        StockLegend() {
            setPreferredSize(new Dimension(0, 22));
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setFont(Theme.SMALL.deriveFont(11.5f));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int x = 0;
            for (StockSeverity severity : StockSeverity.values()) {
                g2.setColor(toneOf(severity));
                g2.fillOval(x, 6, 10, 10);
                g2.setColor(Theme.MUTED);
                g2.drawString(severity.label(), x + 16, 15);
                x += 16 + fm.stringWidth(severity.label()) + 18;
            }
            g2.dispose();
        }
    }

    /** One medication below its reorder level: a coloured dot, the name, units left and a fill bar. */
    private static final class StockRow extends JPanel {
        private final Medication med;
        private final boolean shaded;

        StockRow(Medication med, boolean shaded) {
            this.med = med;
            this.shaded = shaded;
            setOpaque(false);
            setAlignmentX(0f);
            setPreferredSize(new Dimension(0, 48));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            Theme.smooth(g2);
            if (shaded) {
                g2.setColor(Theme.ROW_ALT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            java.awt.Color tone = toneOf(StockSeverity.of(med));
            g2.setColor(tone);
            g2.fillOval(12, getHeight() / 2 - 6, 12, 12);
            g2.setColor(Theme.TEXT);
            g2.setFont(Theme.BOLD);
            g2.drawString(med.name(), 36, 20);
            String units = med.stock() + " / " + med.reorderLevel();
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.SMALL);
            java.awt.FontMetrics fm = g2.getFontMetrics();
            g2.drawString(units, getWidth() - 12 - fm.stringWidth(units), 20);
            int barX = 36;
            int barW = getWidth() - 36 - 12;
            g2.setColor(new java.awt.Color(0xE3EAF3));
            g2.fillRoundRect(barX, 30, barW, 6, 6, 6);
            double share = Math.min(1.0, med.stock() / (double) Math.max(1, med.reorderLevel()));
            if (share > 0) {
                g2.setColor(tone);
                g2.fillRoundRect(barX, 30, Math.max(6, (int) (barW * share)), 6, 6, 6);
            }
            g2.dispose();
        }
    }
}
