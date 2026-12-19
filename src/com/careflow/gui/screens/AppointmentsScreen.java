package com.careflow.gui.screens;

import com.careflow.app.Application;
import com.careflow.dto.AppointmentView;
import com.careflow.dto.SlotView;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.Icons;
import com.careflow.gui.components.ModernScrollBarUI;
import com.careflow.gui.components.MonthGrid;
import com.careflow.gui.components.ScheduleGrid;
import com.careflow.gui.components.StatusLegend;
import com.careflow.gui.presenter.CalendarRange;
import com.careflow.gui.presenter.CalendarRange.Mode;
import com.careflow.gui.support.ArabicWeek;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.Screen;
import com.careflow.gui.theme.Theme;
import com.careflow.model.Doctor;
import com.careflow.security.Permission;
import com.careflow.util.DisplayNames;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Appointments by day, week, month, or as a list. */
public class AppointmentsScreen extends Screen {

    private static final Doctor EVERYONE = null;

    private final JComboBox<Doctor> doctorBox;
    private final JLabel rangeLabel = new JLabel();
    private final Map<Mode, AppButton> modeButtons = new LinkedHashMap<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final ScheduleGrid grid = new ScheduleGrid();
    private final MonthGrid month = new MonthGrid();
    private final DataTable<AppointmentView> list = new DataTable<>(
            new DataTable.Column<>("Date", v -> Formats.DAY.format(v.appointment().date()), 100),
            new DataTable.Column<>("Time", v -> Formats.time(v.appointment().startTime()), 60),
            new DataTable.Column<>("Patient", AppointmentView::patientName, 170),
            new DataTable.Column<>("Doctor", AppointmentView::doctorName, 150),
            new DataTable.Column<>("Department", AppointmentView::departmentName, 120),
            new DataTable.Column<>("Reason", v -> v.appointment().reason(), 150),
            new DataTable.Column<>("Status", v -> new Chip(v.appointment().status().label(),
                    Formats.tone(v.appointment().status())), 110));
    private final CalendarRange range = new CalendarRange(LocalDate.now(), Formats::date);
    private boolean loadingDoctors;
    private List<Doctor> doctors = List.of();

    public AppointmentsScreen(Application app) {
        super(app, EventType.APPOINTMENTS, EventType.QUEUE, EventType.STAFF);
        addBookButton();

        doctorBox = Fields.combo(new ArrayList<>(), d -> DisplayNames.doctor(d.fullName()), "All doctors");
        doctorBox.setPreferredSize(new Dimension(176, 40));
        doctorBox.addActionListener(e -> {
            if (!loadingDoctors) {
                reload();
            }
        });
        body.setOpaque(false);
        body.add(scroll(grid), "grid");
        body.add(scroll(month), "month");
        body.add(list.component(), "list");

        Card card = new Card(new BorderLayout(0, 12), 16);
        card.add(header(), BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        wireActions();
    }

    private void addBookButton() {
        AppButton book = AppButton.primary("Book appointment").withIcon(Icons.Name.PLUS)
                .availableTo(hospital.can(Permission.APPOINTMENT_MANAGE), "Receptionist");
        book.addActionListener(e -> {
            if (BookingDialog.open(this, hospital, selectedDoctorId(), range.focus(), null)) {
                reload();
            }
        });
        add(actions(book), BorderLayout.NORTH);
    }

    private JPanel header() {
        AppButton prev = AppButton.iconOnly(Icons.Name.ARROW_LEFT, "Previous");
        AppButton next = AppButton.iconOnly(Icons.Name.ARROW_RIGHT, "Next");
        AppButton today = AppButton.secondary("Today");
        prev.addActionListener(e -> shift(-1));
        next.addActionListener(e -> shift(1));
        today.addActionListener(e -> { range.focusOn(LocalDate.now()); reload(); });
        rangeLabel.setFont(Theme.HEADING.deriveFont(16f));
        rangeLabel.setForeground(Theme.HEADLINE);
        rangeLabel.setPreferredSize(new Dimension(200, 40));
        rangeLabel.setHorizontalAlignment(JLabel.CENTER);

        for (Mode m : Mode.values()) {
            AppButton b = AppButton.secondary(m.label());
            b.addActionListener(e -> setMode(m));
            modeButtons.put(m, b);
        }
        styleModes();

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(doctorBox);
        left.add(prev);
        left.add(rangeLabel);
        left.add(next);
        left.add(today);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        modeButtons.values().forEach(right::add);
        JPanel tools = new JPanel(new BorderLayout());
        tools.setOpaque(false);
        tools.add(left, BorderLayout.WEST);
        tools.add(right, BorderLayout.EAST);
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(tools, BorderLayout.NORTH);
        top.add(new StatusLegend(), BorderLayout.SOUTH);
        return top;
    }

    private void wireActions() {
        grid.onCellClick((column, slot) -> {
            boolean changed;
            if (slot.occupant() != null) {
                changed = AppointmentActionsDialog.open(this, hospital, slot.occupant());
            } else if (hospital.can(Permission.APPOINTMENT_MANAGE)) {
                String doctorId = range.mode() == Mode.DAY ? (String) column.key() : selectedDoctorId();
                LocalDate date = range.mode() == Mode.DAY ? range.focus() : (LocalDate) column.key();
                changed = BookingDialog.open(this, hospital, doctorId, date, slot.start());
            } else {
                AppButton.explainLocked(this, "Receptionist");
                changed = false;
            }
            if (changed) {
                reload();
            }
        });
        month.onDayPicked(day -> {
            range.focusOn(day);
            setMode(Mode.DAY);
        });
        list.onDoubleClick(v -> {
            if (AppointmentActionsDialog.open(this, hospital, v)) {
                reload();
            }
        });
    }

    private static JScrollPane scroll(java.awt.Component content) {
        JScrollPane pane = new JScrollPane(content);
        ModernScrollBarUI.apply(pane);
        pane.setBorder(null);
        pane.getViewport().setBackground(Theme.SURFACE);
        return pane;
    }

    private void styleModes() {
        modeButtons.forEach((m, button) -> button.setStyleSelected(m == range.mode()));
    }

    private void setMode(Mode newMode) {
        range.setMode(newMode);
        styleModes();
        reload();
    }

    private void shift(int steps) {
        range.shift(steps);
        reload();
    }

    private String selectedDoctorId() {
        Doctor d = (Doctor) doctorBox.getSelectedItem();
        return d == null ? null : d.id();
    }

    @Override
    public void reload() {
        String keep = selectedDoctorId();
        loadingDoctors = true;
        doctorBox.removeAllItems();
        doctorBox.addItem(EVERYONE);
        doctors = hospital.doctors(null, false).orElse(List.of());
        doctors.forEach(doctorBox::addItem);
        for (Doctor d : doctors) {
            if (d.id().equals(keep)) {
                doctorBox.setSelectedItem(d);
            }
        }
        loadingDoctors = false;
        styleModes();

        String doctorId = selectedDoctorId();
        rangeLabel.setText(range.title());
        List<AppointmentView> rows = hospital.appointments(range.from(), range.to(), doctorId).orElse(List.of());
        list.setRows(rows);
        switch (range.mode()) {
            case DAY -> showDay(doctorId);
            case WEEK -> showWeek(doctorId, rows);
            case MONTH -> showMonth(doctorId, rows);
            case LIST -> cards.show(body, "list");
        }
    }

    private void showDay(String doctorId) {
        List<Doctor> shown = doctors.stream().filter(d -> doctorId == null || d.id().equals(doctorId)).toList();
        List<ScheduleGrid.Column> columns = new ArrayList<>();
        TreeSet<LocalTime> hours = new TreeSet<>();
        for (Doctor d : shown) {
            boolean works = d.schedule().worksOn(range.focus());
            columns.add(new ScheduleGrid.Column(DisplayNames.doctor(d.fullName()), d.specialty(), false, !works,
                    hospital.slots(d.id(), range.focus()).orElse(List.of()), d.id()));
            hours.addAll(d.schedule().slotStarts());
        }
        grid.setColumns(columns, new ArrayList<>(hours));
        cards.show(body, "grid");
    }

    private void showWeek(String doctorId, List<AppointmentView> rows) {
        Doctor doctor = doctors.stream().filter(d -> d.id().equals(doctorId)).findFirst().orElse(null);
        List<ScheduleGrid.Column> columns = new ArrayList<>();
        List<LocalTime> extraRows = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = range.from().plusDays(i);
            String title = ArabicWeek.shortName(day.getDayOfWeek()).toUpperCase();
            String subtitle = day.getDayOfMonth() + " " + day.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            if (doctor != null) {
                columns.add(new ScheduleGrid.Column(title, subtitle, day.equals(LocalDate.now()),
                        !doctor.schedule().worksOn(day), hospital.slots(doctor.id(), day).orElse(List.of()), day));
                extraRows.addAll(doctor.schedule().slotStarts());
            } else {
                List<SlotView> appointments = rows.stream()
                        .filter(v -> v.appointment().date().equals(day))
                        .map(v -> new SlotView(v.appointment().startTime(),
                                v.appointment().endTime(), false, false, v))
                        .toList();
                columns.add(new ScheduleGrid.Column(title, subtitle, day.equals(LocalDate.now()),
                        false, appointments, day, true));
            }
        }
        if (doctor == null) {
            doctors.forEach(d -> extraRows.addAll(d.schedule().slotStarts()));
        }
        grid.setColumns(columns, extraRows);
        cards.show(body, "grid");
    }

    private void showMonth(String doctorId, List<AppointmentView> rows) {
        Doctor doctor = doctors.stream().filter(d -> d.id().equals(doctorId)).findFirst().orElse(null);
        Map<LocalDate, List<AppointmentView>> byDay = rows.stream()
                .collect(Collectors.groupingBy(v -> v.appointment().date()));
        month.setMonth(YearMonth.from(range.focus()), byDay, day -> doctor != null && !doctor.schedule().worksOn(day));
        cards.show(body, "month");
    }
}
