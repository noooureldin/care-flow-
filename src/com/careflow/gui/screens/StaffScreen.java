package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.app.Application;
import com.careflow.dto.DepartmentForm;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.components.Tone;
import com.careflow.gui.presenter.StaffView;
import com.careflow.gui.support.ArabicWeek;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.Screen;
import com.careflow.gui.support.UiResults;
import com.careflow.model.Department;
import com.careflow.model.Doctor;
import com.careflow.security.Permission;
import com.careflow.util.DisplayNames;
import com.careflow.util.Money;

import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Doctors and departments, with a switch between the two lists. */
public class StaffScreen extends Screen {

    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final AppButton showDoctors = AppButton.primary("Doctors");
    private final AppButton showDepartments = AppButton.secondary("Departments");
    private final AppButton add = AppButton.primary("Add").withIcon(com.careflow.gui.components.Icons.Name.PLUS);
    private final AppButton edit = AppButton.secondary("Edit");
    private final AppButton toggle = AppButton.secondary("Deactivate");
    private final JPanel detail = new JPanel();
    private final javax.swing.JLabel detailTitle = Fields.heading("Doctor profile");
    private Map<String, String> departmentNames = Map.of();
    private StaffView view = StaffView.DOCTORS;

    private final DataTable<Doctor> doctors = new DataTable<>(
            new DataTable.Column<>("Doctor", d -> DisplayNames.doctor(d.fullName()), 190),
            new DataTable.Column<>("Specialty", Doctor::specialty, 150),
            new DataTable.Column<>("Department", d -> departmentNames.getOrDefault(d.departmentId(), ""), 130),
            new DataTable.Column<>("Fee", d -> Money.format(d.fee(), hospital.currency()), 90),
            new DataTable.Column<>("Status", d -> new Chip(d.active() ? "Active" : "Inactive",
                    d.active() ? Tone.SUCCESS : Tone.NEUTRAL), 90));
    private final DataTable<Department> departments = new DataTable<>(
            new DataTable.Column<>("Department", Department::name, 200),
            new DataTable.Column<>("Description", Department::description, 320),
            new DataTable.Column<>("Doctors", d -> String.valueOf(hospital.doctors(d.id(), false).orElse(java.util.List.of()).size()), 80),
            new DataTable.Column<>("Status", d -> new Chip(d.active() ? "Active" : "Inactive",
                    d.active() ? Tone.SUCCESS : Tone.NEUTRAL), 90));

    public StaffScreen(Application app) {
        super(app, EventType.STAFF);
        boolean manage = hospital.can(Permission.STAFF_MANAGE);
        add.setVisible(manage);
        edit.setVisible(manage);
        toggle.setVisible(manage);

        JPanel switcher = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        switcher.setOpaque(false);
        switcher.add(showDoctors);
        switcher.add(showDepartments);
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(actions(edit, toggle, add), BorderLayout.NORTH);
        top.add(switcher, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        Card doctorCard = new Card();
        doctorCard.add(doctors.component());
        Card departmentCard = new Card();
        departmentCard.add(departments.component());
        body.setOpaque(false);
        body.add(doctorCard, "doctors");
        body.add(departmentCard, "departments");
        detail.setOpaque(false);
        detail.setLayout(new javax.swing.BoxLayout(detail, javax.swing.BoxLayout.Y_AXIS));
        javax.swing.JScrollPane detailScroll = new javax.swing.JScrollPane(detail, javax.swing.JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, javax.swing.JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        com.careflow.gui.components.ModernScrollBarUI.apply(detailScroll);
        detailScroll.setBorder(null);
        detailScroll.setOpaque(false);
        detailScroll.getViewport().setOpaque(false);
        Card detailCard = new Card(new BorderLayout(0, 8), 16);
        detailCard.add(detailTitle, BorderLayout.NORTH);
        detailCard.add(detailScroll, BorderLayout.CENTER);
        detailCard.setPreferredSize(new Dimension(370, 0));
        JPanel content = new JPanel(new BorderLayout(16, 0));
        content.setOpaque(false);
        content.add(body, BorderLayout.CENTER);
        content.add(detailCard, BorderLayout.EAST);
        add(content, BorderLayout.CENTER);

        showDoctors.addActionListener(e -> switchTo(true));
        showDepartments.addActionListener(e -> switchTo(false));
        doctors.onSelect(s -> { updateButtons(); showDoctorProfile(s); });
        departments.onSelect(s -> { updateButtons(); showDepartmentProfile(s); });
        add.addActionListener(e -> addNew());
        edit.addActionListener(e -> editSelected());
        toggle.addActionListener(e -> toggleSelected());
        updateButtons();
    }

    private void switchTo(boolean doctorList) {
        view = doctorList ? StaffView.DOCTORS : StaffView.DEPARTMENTS;
        cards.show(body, doctorList ? "doctors" : "departments");
        showDoctors.setStyleSelected(doctorList);
        showDepartments.setStyleSelected(!doctorList);
        if (doctorList) {
            showDoctorProfile(doctors.selected());
        } else {
            showDepartmentProfile(departments.selected());
        }
        updateButtons();
        reload();
    }

    private void fill(java.util.function.Consumer<JPanel> content) {
        detail.removeAll();
        content.accept(detail);
        detail.revalidate();
        detail.repaint();
    }

    private void showDoctorProfile(Optional<Doctor> selection) {
        detailTitle.setText(StaffView.DOCTORS.profileTitle());
        fill(panel -> {
            if (selection.isEmpty()) {
                panel.add(left(Fields.muted(StaffView.DOCTORS.emptyPrompt())));
                return;
            }
            Doctor d = selection.get();
            panel.add(profileHeader(DisplayNames.doctor(d.fullName()), d.specialty(), d.active(),
                    PatientFile.initials(d.fullName())));
            panel.add(javax.swing.Box.createVerticalStrut(12));
            JPanel facts = new JPanel();
            facts.setLayout(new javax.swing.BoxLayout(facts, javax.swing.BoxLayout.Y_AXIS));
            facts.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 14, 10, 14));
            facts.add(PatientFile.fact("Department", departmentNames.getOrDefault(d.departmentId(), "-")));
            facts.add(PatientFile.fact("Hours", Formats.time(d.schedule().start()) + " - " + Formats.time(d.schedule().end())));
            facts.add(PatientFile.fact("Slot", d.schedule().slotMinutes() + " minutes"));
            facts.add(PatientFile.fact("Fee", Money.format(d.fee(), hospital.currency())));
            facts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
            panel.add(new PatientFile.Rounded(facts));
            panel.add(javax.swing.Box.createVerticalStrut(14));
            panel.add(PatientFile.section("Working days"));
            panel.add(left(new DayStrip(d.schedule().days())));
            if (hospital.can(Permission.APPOINTMENT_VIEW)) {
                java.time.LocalDate today = java.time.LocalDate.now();
                var upcoming = hospital.appointments(today, today.plusDays(7), d.id()).orElse(java.util.List.of());
                panel.add(javax.swing.Box.createVerticalStrut(14));
                panel.add(PatientFile.section("Next 7 days  (" + upcoming.size() + " appointments)"));
                if (upcoming.isEmpty()) {
                    panel.add(PatientFile.note("No appointments booked."));
                }
                for (var v : upcoming.stream().limit(6).toList()) {
                    panel.add(PatientFile.row(Formats.DAY.format(v.appointment().date()) + "  "
                            + Formats.time(v.appointment().startTime()) + "  \u2022  " + v.patientName(), null));
                }
            }
        });
    }

    private void showDepartmentProfile(Optional<Department> selection) {
        detailTitle.setText(StaffView.DEPARTMENTS.profileTitle());
        fill(panel -> {
            if (selection.isEmpty()) {
                panel.add(left(Fields.muted(StaffView.DEPARTMENTS.emptyPrompt())));
                return;
            }
            Department dep = selection.get();
            var team = hospital.doctors(dep.id(), false).orElse(java.util.List.of());
            panel.add(profileHeader(dep.name(), StaffView.teamSize(team.size()), dep.active(),
                    PatientFile.initials(dep.name())));
            panel.add(javax.swing.Box.createVerticalStrut(12));
            panel.add(left(Fields.muted(dep.description().isBlank() ? "No description." : dep.description())));
            panel.add(javax.swing.Box.createVerticalStrut(14));
            panel.add(PatientFile.section("Doctors"));
            if (team.isEmpty()) {
                panel.add(PatientFile.note("No active doctors in this department."));
            }
            for (Doctor d : team) {
                panel.add(PatientFile.row(DisplayNames.doctor(d.fullName()) + "  \u2022  " + d.specialty(), null));
            }
        });
    }

    private static JPanel profileHeader(String title, String subtitle, boolean active, String initials) {
        JPanel box = new JPanel(new BorderLayout(14, 0));
        box.setOpaque(false);
        box.setAlignmentX(0f);
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        box.add(new PatientFile.Avatar(initials), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new javax.swing.BoxLayout(text, javax.swing.BoxLayout.Y_AXIS));
        text.add(javax.swing.Box.createVerticalGlue());
        text.add(Fields.heading(title));
        text.add(Fields.muted(subtitle));
        text.add(javax.swing.Box.createVerticalGlue());
        box.add(text, BorderLayout.CENTER);
        JPanel east = new JPanel(new java.awt.GridBagLayout());
        east.setOpaque(false);
        east.add(new com.careflow.gui.components.Badge(active ? "Active" : "Inactive", active ? Tone.SUCCESS : Tone.NEUTRAL));
        box.add(east, BorderLayout.EAST);
        return box;
    }

    private static JPanel left(java.awt.Component c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setAlignmentX(0f);
        p.add(c, BorderLayout.WEST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height + 4));
        return p;
    }

    /** Seven small day pills, Saturday first; the days the doctor works are filled. */
    private static final class DayStrip extends javax.swing.JComponent {
        private final java.util.Set<java.time.DayOfWeek> working;

        DayStrip(java.util.Set<java.time.DayOfWeek> working) {
            this.working = working;
            setPreferredSize(new Dimension(300, 34));
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            com.careflow.gui.theme.Theme.smooth(g2);
            g2.setFont(com.careflow.gui.theme.Theme.SMALL_BOLD);
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int x = 0;
            for (java.time.DayOfWeek day : ArabicWeek.days()) {
                boolean on = working.contains(day);
                g2.setColor(on ? com.careflow.gui.theme.Theme.PRIMARY : com.careflow.gui.theme.Theme.TAB);
                g2.fillRoundRect(x, 2, 40, 28, 14, 14);
                g2.setColor(on ? java.awt.Color.WHITE : com.careflow.gui.theme.Theme.MUTED);
                String name = ArabicWeek.shortName(day);
                g2.drawString(name, x + (40 - fm.stringWidth(name)) / 2, 2 + (28 - fm.getHeight()) / 2 + fm.getAscent());
                x += 43;
            }
            g2.dispose();
        }
    }

    private void updateButtons() {
        boolean doctorsVisible = view == StaffView.DOCTORS;
        boolean has = doctorsVisible ? doctors.selected().isPresent() : departments.selected().isPresent();
        edit.setEnabled(has);
        toggle.setEnabled(has);
        add.setText(view.addLabel());
        if (doctorsVisible) {
            doctors.selected().ifPresent(d -> toggle.setText(StaffView.toggleLabel(d.active())));
        } else {
            departments.selected().ifPresent(d -> toggle.setText(StaffView.toggleLabel(d.active())));
        }
    }

    private void addNew() {
        if (view == StaffView.DOCTORS) {
            if (DoctorDialog.open(this, hospital, Optional.empty())) {
                reload();
            }
        } else if (departmentDialog(Optional.empty())) {
            reload();
        }
    }

    private void editSelected() {
        if (view == StaffView.DOCTORS) {
            doctors.selected().ifPresent(d -> {
                if (DoctorDialog.open(this, hospital, Optional.of(d))) {
                    reload();
                }
            });
        } else {
            departments.selected().ifPresent(d -> {
                if (departmentDialog(Optional.of(d))) {
                    reload();
                }
            });
        }
    }

    private void toggleSelected() {
        if (view == StaffView.DOCTORS) {
            doctors.selected().ifPresent(d -> UiResults.report(this, hospital.setDoctorActive(d.id(), !d.active()),
                    view.toggledMessage(d.active())));
        } else {
            departments.selected().ifPresent(d -> UiResults.report(this, hospital.setDepartmentActive(d.id(), !d.active()),
                    view.toggledMessage(d.active())));
        }
        reload();
    }

    private boolean departmentDialog(Optional<Department> existing) {
        Department d = existing.orElse(null);
        JTextField name = Fields.text(20);
        JTextField description = Fields.text(20);
        if (d != null) {
            name.setText(d.name());
            description.setText(d.description());
        }
        Fields.Form form = new Fields.Form().add("Name", name).add("Description", description);
        form.setPreferredSize(new Dimension(400, 150));
        return FormDialog.show(this, d == null ? "Add department" : "Edit department", d == null ? "Add" : "Save", form, () -> {
            DepartmentForm data = new DepartmentForm(name.getText(), description.getText());
            var result = d == null ? hospital.addDepartment(data) : hospital.updateDepartment(d.id(), data);
            if (result.isOk()) {
                UiResults.report(this, result, d == null ? Messages.get("staff-screen.department-added") : Messages.get("staff-screen.department-updated"));
            }
            return result;
        });
    }

    @Override
    public void reload() {
        departmentNames = hospital.departments(true).orElse(java.util.List.of()).stream()
                .collect(Collectors.toMap(Department::id, Department::name));
        doctors.setRows(hospital.doctors(null, true).orElse(java.util.List.of()));
        departments.setRows(hospital.departments(true).orElse(java.util.List.of()).stream()
                .sorted(Comparator.comparing(Department::name)).toList());
        updateButtons();
    }
}
