package com.careflow.gui.components;

import com.careflow.dto.SlotView;
import com.careflow.facade.AppointmentOperations;
import com.careflow.gui.support.Formats;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/** A date field plus the free times of one doctor on that date. */
public class SlotPicker extends JPanel {

    private final AppointmentOperations hospital;
    private final DateField date;
    private final JComboBox<LocalTime> times = Fields.combo(List.of(), t -> Formats.time(t));
    private String doctorId;

    public SlotPicker(AppointmentOperations hospital, LocalDate initial) {
        super(new GridLayout(1, 2, 12, 0));
        setOpaque(false);
        this.hospital = hospital;
        this.date = new DateField(initial);
        add(wrap("Date (yyyy-mm-dd)", date));
        add(wrap("Time", times));
        date.onChange(d -> refresh());
    }

    private static JPanel wrap(String caption, javax.swing.JComponent field) {
        JPanel p = new JPanel(new java.awt.BorderLayout(0, 4));
        p.setOpaque(false);
        p.add(Fields.caption(caption), java.awt.BorderLayout.NORTH);
        p.add(field, java.awt.BorderLayout.CENTER);
        return p;
    }

    public void setDoctor(String newDoctorId) {
        this.doctorId = newDoctorId;
        refresh();
    }

    public void select(LocalTime time) {
        if (time != null) {
            times.setSelectedItem(time);
        }
    }

    public Optional<LocalDate> date() {
        return date.date();
    }

    public boolean isDateMalformed() {
        return date.isMalformed();
    }

    public LocalTime time() {
        return (LocalTime) times.getSelectedItem();
    }

    public void refresh() {
        times.removeAllItems();
        if (doctorId == null || date.date().isEmpty()) {
            return;
        }
        hospital.slots(doctorId, date.date().get()).ifOk(slots -> {
            for (SlotView slot : slots) {
                if (slot.bookable()) {
                    times.addItem(slot.start());
                }
            }
        });
    }
}
