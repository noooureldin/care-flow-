package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.app.Application;
import com.careflow.dto.UserForm;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.Icons;
import com.careflow.gui.theme.Theme;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.components.SegmentedTabs;
import com.careflow.gui.components.Tone;
import com.careflow.gui.support.Screen;
import com.careflow.gui.support.UiResults;
import com.careflow.model.Doctor;
import com.careflow.model.Role;
import com.careflow.model.User;
import com.careflow.service.SettingsService;
import com.careflow.util.DisplayNames;
import com.careflow.util.Result;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Administration: staff accounts and system settings. */
public class AdminScreen extends Screen {

    private final DataTable<User> users = new DataTable<>(
            new DataTable.Column<>("Username", User::username, 140),
            new DataTable.Column<>("Name", User::fullName, 190),
            new DataTable.Column<>("Role", u -> u.role().label(), 120),
            new DataTable.Column<>("Linked doctor", u -> doctorName(u.doctorId()), 170),
            new DataTable.Column<>("Status", u -> new Chip(u.active() ? "Active" : "Disabled",
                    u.active() ? Tone.SUCCESS : Tone.NEUTRAL), 100));
    private final AppButton edit = AppButton.secondary("Edit");
    private final AppButton toggle = AppButton.secondary("Disable");
    private final Map<String, JTextField> settingFields = new LinkedHashMap<>();
    private final JComboBox<String> ordering = Fields.combo(List.of("FIFO", "PRIORITY", "PRIORITY_AGING"), o -> switch (o) {
        case "FIFO" -> "First come, first served";
        case "PRIORITY" -> "By priority only";
        default -> "By priority, longer waits move up";
    });
    private final com.careflow.gui.components.StatCard totalUsers = new com.careflow.gui.components.StatCard("Total Users", Theme.PRIMARY, Icons.Name.USERS);
    private final com.careflow.gui.components.StatCard activeUsers = new com.careflow.gui.components.StatCard("Active", Theme.SUCCESS, Icons.Name.CHECK);
    private final com.careflow.gui.components.StatCard disabledUsers = new com.careflow.gui.components.StatCard("Disabled", Theme.ORANGE, Icons.Name.SHIELD);
    private final com.careflow.gui.components.StatCard doctorUsers = new com.careflow.gui.components.StatCard("Doctor Accounts", Theme.ACCENT, Icons.Name.PEOPLE);
    private List<Doctor> doctors = List.of();

    public AdminScreen(Application app) {
        super(app, EventType.USERS, EventType.SETTINGS, EventType.STAFF);
        AppButton add = AppButton.primary("New user").withIcon(Icons.Name.PLUS);
        add.addActionListener(e -> {
            if (userDialog(Optional.empty())) {
                reload();
            }
        });
        add(actions(edit, toggle, add), BorderLayout.NORTH);

        Card userCard = new Card();
        userCard.add(users.component());
        SegmentedTabs tabs = new SegmentedTabs().addTab("Users", userCard).addTab("Settings", settingsPage());
        JPanel counters = new JPanel(new java.awt.GridLayout(1, 4, 16, 0));
        counters.setOpaque(false);
        counters.add(totalUsers);
        counters.add(activeUsers);
        counters.add(disabledUsers);
        counters.add(doctorUsers);
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(counters, BorderLayout.NORTH);
        body.add(tabs, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        users.onSelect(sel -> {
            edit.setEnabled(sel.isPresent());
            toggle.setEnabled(sel.isPresent());
            sel.ifPresent(u -> toggle.setText(u.active() ? "Disable" : "Enable"));
        });
        edit.addActionListener(e -> users.selected().ifPresent(u -> {
            if (userDialog(Optional.of(u))) {
                reload();
            }
        }));
        toggle.addActionListener(e -> users.selected().ifPresent(u -> {
            if (UiResults.report(this, hospital.setUserActive(u.id(), !u.active()),
                    u.active() ? Messages.get("admin-screen.account-disabled") : Messages.get("admin-screen.account-enabled"))) {
                reload();
            }
        }));
        edit.setEnabled(false);
        toggle.setEnabled(false);
    }

    private String doctorName(String id) {
        return doctors.stream().filter(d -> d.id().equals(id)).map(d -> DisplayNames.doctor(d.fullName())).findFirst().orElse("");
    }

    private JPanel settingsPage() {
        Fields.Form general = new Fields.Form();
        addSetting(general, SettingsService.HOSPITAL_NAME, "Hospital name (shown at the top of every page)");
        addSetting(general, SettingsService.CURRENCY, "Currency code (for example EGP)");
        addSetting(general, SettingsService.BOOKING_HORIZON_DAYS, "Days ahead an appointment can be booked");

        Fields.Form queue = new Fields.Form();
        queue.add("How the waiting room is ordered", ordering);
        addPair(queue, SettingsService.QUEUE_AGING_MINUTES, "Minutes before a long wait raises priority",
                SettingsService.QUEUE_MAX_MISSED_CALLS, "Missed calls before no-show");
        addPair(queue, SettingsService.CHILD_AGE, "Children get priority up to age",
                SettingsService.SENIOR_AGE, "Seniors get priority from age");

        AppButton save = AppButton.primary("Save settings").withIcon(Icons.Name.CHECK);
        save.addActionListener(e -> {
            Map<String, String> changes = new LinkedHashMap<>();
            settingFields.forEach((key, field) -> changes.put(key, field.getText()));
            changes.put(SettingsService.QUEUE_ORDERING, (String) ordering.getSelectedItem());
            if (UiResults.report(this, hospital.updateSettings(changes), Messages.get("admin-screen.settings-saved"))) {
                reload();
            }
        });
        JPanel saveRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        saveRow.setOpaque(false);
        saveRow.add(save);

        JPanel columns = new JPanel(new java.awt.GridLayout(1, 2, 16, 0));
        columns.setOpaque(false);
        columns.add(settingsCard("General", "Name, currency and booking limits", general));
        columns.add(settingsCard("Patient queue", "Who is called first, and when a patient counts as absent", queue));
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        page.add(columns, BorderLayout.NORTH);
        page.add(saveRow, BorderLayout.CENTER);
        return page;
    }

    private static Card settingsCard(String title, String subtitle, Fields.Form form) {
        Card card = new Card(new BorderLayout(0, 14), 20);
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new javax.swing.BoxLayout(head, javax.swing.BoxLayout.Y_AXIS));
        head.add(Fields.heading(title));
        head.add(Fields.muted(subtitle));
        card.add(head, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private void addSetting(Fields.Form form, String key, String caption) {
        JTextField field = Fields.text(20);
        settingFields.put(key, field);
        form.add(caption, field);
    }

    private void addPair(Fields.Form form, String keyA, String captionA, String keyB, String captionB) {
        JTextField a = Fields.text(10);
        JTextField b = Fields.text(10);
        settingFields.put(keyA, a);
        settingFields.put(keyB, b);
        form.addPair(captionA, a, captionB, b);
    }

    private boolean userDialog(Optional<User> existing) {
        User u = existing.orElse(null);
        JTextField username = Fields.text(14);
        JTextField fullName = Fields.text(18);
        JComboBox<Role> role = Fields.combo(List.of(Role.values()), Role::label);
        JComboBox<Doctor> doctor = Fields.combo(doctors, d -> DisplayNames.doctor(d.fullName()));
        JPasswordField password = Fields.revealablePassword(14);
        if (u != null) {
            username.setText(u.username());
            username.setEnabled(false);
            fullName.setText(u.fullName());
            role.setSelectedItem(u.role());
            doctors.stream().filter(d -> d.id().equals(u.doctorId())).findFirst().ifPresent(doctor::setSelectedItem);
        }
        doctor.setEnabled(role.getSelectedItem() == Role.DOCTOR);
        role.addActionListener(e -> doctor.setEnabled(role.getSelectedItem() == Role.DOCTOR));
        Fields.Form form = new Fields.Form()
                .addPair("Username", username, "Full name", fullName)
                .addPair("Role", role, "Doctor profile (doctors only)", doctor)
                .add(u == null ? "Password (6+ characters with a letter and a digit)" : "New password (leave empty to keep the current one)", password);
        form.setPreferredSize(new Dimension(520, 230));
        return FormDialog.show(this, u == null ? "New user" : "Edit user", u == null ? "Create" : "Save", form, () -> {
            Doctor d = (Doctor) doctor.getSelectedItem();
            UserForm data = new UserForm(username.getText(), fullName.getText(), (Role) role.getSelectedItem(),
                    role.getSelectedItem() == Role.DOCTOR && d != null ? d.id() : null, new String(password.getPassword()));
            Result<User> r = u == null ? hospital.createUser(data) : hospital.updateUser(u.id(), data);
            if (r.isOk()) {
                UiResults.report(this, r, u == null ? Messages.get("admin-screen.user-created") : Messages.get("admin-screen.user-updated"));
            }
            return r;
        });
    }

    @Override
    public void reload() {
        doctors = hospital.doctors(null, true).orElse(List.of());
        hospital.users().ifOk(list -> {
            users.setRows(list);
            long active = list.stream().filter(User::active).count();
            totalUsers.show(String.valueOf(list.size()), "accounts in the system");
            activeUsers.show(String.valueOf(active), "can sign in");
            disabledUsers.show(String.valueOf(list.size() - active), "sign-in switched off");
            doctorUsers.show(String.valueOf(list.stream().filter(u -> u.role() == Role.DOCTOR).count()), "linked to a doctor profile");
        });
        hospital.settings().ifOk(values -> {
            values.forEach((key, value) -> {
                if (key.equals(SettingsService.QUEUE_ORDERING)) {
                    ordering.setSelectedItem(value);
                } else if (settingFields.containsKey(key)) {
                    settingFields.get(key).setText(value);
                }
            });
        });
    }
}
