package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.app.Application;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.ReportData;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.DateField;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.StatCard;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.Screen;
import com.careflow.gui.support.UiResults;
import com.careflow.gui.theme.Theme;
import com.careflow.util.Money;
import com.careflow.util.Result;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Operational and financial figures for a chosen period, with CSV export. */
public class ReportsScreen extends Screen {

    private final DateField from = new DateField(LocalDate.now().withDayOfMonth(1));
    private final DateField to = new DateField(LocalDate.now());
    private final StatCard appointments = new StatCard("Appointments", Theme.INFO, com.careflow.gui.components.Icons.Name.CALENDAR);
    private final StatCard revenue = new StatCard("Revenue Collected", Theme.SUCCESS, com.careflow.gui.components.Icons.Name.DOLLAR);
    private final StatCard outstanding = new StatCard("Outstanding Balance", Theme.DANGER, com.careflow.gui.components.Icons.Name.CLOCK);
    private final HorizontalBars byDoctor = new HorizontalBars(Theme.PRIMARY);
    private final HorizontalBars byDepartment = new HorizontalBars(Theme.INFO);
    private final HorizontalBars byStatus = new HorizontalBars(Theme.WARNING);
    private final DataTable<InvoiceView> unpaid = new DataTable<>(
            new DataTable.Column<>("Invoice", v -> v.invoice().id(), 100),
            new DataTable.Column<>("Patient", InvoiceView::patientName, 170),
            new DataTable.Column<>("Remaining", v -> Money.format(v.totals().remaining(), hospital.currency()), 110),
            new DataTable.Column<>("Status", v -> new Chip(v.totals().status().label(), Formats.tone(v.totals().status())), 120));

    public ReportsScreen(Application app) {
        super(app, EventType.BILLING, EventType.APPOINTMENTS);
        AppButton export = AppButton.secondary("Export CSV");
        export.addActionListener(e -> export());
        add(actions(export), BorderLayout.NORTH);

        AppButton run = AppButton.primary("Show report");
        run.addActionListener(e -> reload());
        JPanel range = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        range.setOpaque(false);
        range.add(Fields.muted("From"));
        range.add(from);
        range.add(Fields.muted("To"));
        range.add(to);
        range.add(run);

        JPanel stats = new JPanel(new GridLayout(1, 3, 16, 0));
        stats.setOpaque(false);
        stats.add(appointments);
        stats.add(revenue);
        stats.add(outstanding);

        JPanel charts = new JPanel(new GridLayout(1, 3, 16, 0));
        charts.setOpaque(false);
        charts.add(titled("By doctor", byDoctor));
        charts.add(titled("By department", byDepartment));
        charts.add(titled("By status", byStatus));
        JPanel lower = new JPanel(new BorderLayout(0, 16));
        lower.setOpaque(false);
        lower.add(charts, BorderLayout.NORTH);
        lower.add(titled("Unpaid invoices", unpaid.component()), BorderLayout.CENTER);
        charts.setPreferredSize(new java.awt.Dimension(0, 230));

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        top.add(range, BorderLayout.NORTH);
        top.add(stats, BorderLayout.CENTER);
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(lower, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private static Card titled(String title, java.awt.Component content) {
        Card card = new Card(new BorderLayout(0, 10), 16);
        card.add(Fields.heading(title), BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private boolean validRange() {
        if (from.isMalformed() || to.isMalformed()) {
            UiResults.report(this, Result.fail(Messages.get("reports-screen.dates-must-be-written-as")), null);
            return false;
        }
        return true;
    }

    @Override
    public void reload() {
        if (!validRange()) {
            return;
        }
        Result<ReportData> result = hospital.report(from.dateOrNull(), to.dateOrNull());
        if (!UiResults.report(this, result, null)) {
            return;
        }
        ReportData r = result.get();
        String currency = hospital.currency();
        appointments.show(String.valueOf(r.totalAppointments()), Formats.date(r.from()) + " - " + Formats.date(r.to()));
        revenue.show(Money.format(r.totalRevenue(), currency), "payments received in the period");
        outstanding.show(Money.format(r.outstandingBalance(), currency), r.unpaidInvoices().size() + " open invoices");
        byDoctor.set(r.appointmentsByDoctor().stream().map(n -> Map.entry(n.name(), n.count())).toList());
        byDepartment.set(r.appointmentsByDepartment().stream().map(n -> Map.entry(n.name(), n.count())).toList());
        byStatus.set(r.appointmentsByStatus().entrySet().stream().map(e -> Map.entry(e.getKey(), e.getValue())).toList());
        unpaid.setRows(r.unpaidInvoices());
    }

    private void export() {
        if (!validRange()) {
            return;
        }
        Result<List<String>> lines = hospital.exportReport(from.dateOrNull(), to.dateOrNull());
        if (!UiResults.report(this, lines, null)) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("careflow-report-" + from.dateOrNull() + "-to-" + to.dateOrNull() + ".csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                Files.write(chooser.getSelectedFile().toPath(), lines.get(), StandardCharsets.UTF_8);
                UiResults.report(this, Result.done(), Messages.get("reports-screen.report-exported"));
            } catch (IOException e) {
                UiResults.report(this, Result.fail(Messages.get("reports-screen.the-file-could-not-be", e.getMessage())), null);
            }
        }
    }

    /** Labelled horizontal bars scaled to the largest value. */
    private static final class HorizontalBars extends JComponent {
        private List<Map.Entry<String, Integer>> rows = List.of();
        private final java.awt.Color colour;

        HorizontalBars(java.awt.Color colour) {
            this.colour = colour;
        }

        void set(List<Map.Entry<String, Integer>> newRows) {
            this.rows = newRows;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setFont(Theme.SMALL);
            FontMetrics fm = g2.getFontMetrics();
            int max = rows.stream().mapToInt(Map.Entry::getValue).max().orElse(1);
            int labelWidth = 135;
            int y = 4;
            if (rows.isEmpty()) {
                g2.setColor(Theme.MUTED);
                g2.drawString("No data in this period", 0, 20);
            }
            for (Map.Entry<String, Integer> row : rows) {
                g2.setColor(Theme.TEXT);
                String label = row.getKey();
                while (fm.stringWidth(label) > labelWidth - 8 && label.length() > 3) {
                    label = label.substring(0, label.length() - 2);
                }
                g2.drawString(label, 0, y + 15);
                int barMax = getWidth() - labelWidth - 36;
                int w = max == 0 ? 0 : Math.max(row.getValue() == 0 ? 0 : 4, barMax * row.getValue() / max);
                g2.setColor(colour);
                g2.fillRoundRect(labelWidth, y + 3, w, 14, 8, 8);
                g2.setColor(Theme.MUTED);
                g2.drawString(String.valueOf(row.getValue()), labelWidth + w + 8, y + 15);
                y += 26;
            }
            g2.dispose();
        }
    }
}
