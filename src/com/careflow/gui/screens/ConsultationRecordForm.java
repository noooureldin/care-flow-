package com.careflow.gui.screens;

import com.careflow.dto.ConsultationForm;
import com.careflow.dto.VitalsInput;
import com.careflow.gui.components.Fields;
import com.careflow.gui.theme.Theme;
import com.careflow.model.Consultation;
import com.careflow.model.VitalSigns;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.List;

/** The medical record being written: symptoms, vital signs, diagnosis and notes, as two tabs of fields. */
final class ConsultationRecordForm {

    private final JTextArea symptoms = new JTextArea(5, 30);
    private final JTextArea diagnosis = new JTextArea(5, 30);
    private final JTextArea notes = new JTextArea(5, 30);
    private final JTextField pressure = Fields.text(8);
    private final JTextField heartRate = Fields.text(6);
    private final JTextField temperature = Fields.text(6);
    private final JTextField oxygen = Fields.text(6);

    ConsultationRecordForm() {
        for (JTextArea area : List.of(symptoms, diagnosis, notes)) {
            area.setFont(Theme.BODY);
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        }
    }

    JPanel examinationTab() {
        JPanel tiles = new JPanel(new GridLayout(1, 4, 12, 0));
        tiles.setOpaque(false);
        tiles.add(vitalTile("Blood pressure", "mmHg", pressure));
        tiles.add(vitalTile("Heart rate", "bpm", heartRate));
        tiles.add(vitalTile("Temperature", "°C", temperature));
        tiles.add(vitalTile("Oxygen", "%", oxygen));
        JPanel column = new JPanel(new BorderLayout(0, 16));
        column.setOpaque(false);
        column.add(section("Vital signs", tiles), BorderLayout.NORTH);
        column.add(section("Symptoms", scroll(symptoms)), BorderLayout.CENTER);
        return column;
    }

    JPanel diagnosisTab() {
        Fields.Form form = new Fields.Form()
                .add("Diagnosis", scroll(diagnosis))
                .add("Notes", scroll(notes));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(form, BorderLayout.NORTH);
        return top;
    }

    void fill(Consultation c) {
        symptoms.setText(c.symptoms());
        VitalSigns v = c.vitals() == null ? VitalSigns.NONE : c.vitals();
        pressure.setText(v.bloodPressure());
        heartRate.setText(text(v.heartRate()));
        temperature.setText(text(v.temperature()));
        oxygen.setText(text(v.oxygenSaturation()));
        diagnosis.setText(c.diagnosis());
        notes.setText(c.notes());
    }

    ConsultationForm toForm() {
        return new ConsultationForm(symptoms.getText(),
                new VitalsInput(pressure.getText(), heartRate.getText(), temperature.getText(), oxygen.getText()),
                diagnosis.getText(), notes.getText());
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private static JPanel section(String title, JComponent content) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.add(Fields.heading(title), BorderLayout.NORTH);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    /** A large soft tile: the vital's name, then its value typed in big numbers, then its unit. */
    private static JPanel vitalTile(String name, String unit, JTextField field) {
        field.setFont(Theme.BIG_NUMBER.deriveFont(24f));
        field.setForeground(Theme.HEADLINE);
        JPanel tile = new JPanel(new BorderLayout(0, 4));
        tile.setOpaque(false);
        JLabel label = Fields.caption(name);
        tile.add(label, BorderLayout.NORTH);
        tile.add(field, BorderLayout.CENTER);
        tile.add(Fields.muted(unit), BorderLayout.SOUTH);
        return tile;
    }

    private static JScrollPane scroll(JTextArea area) {
        JScrollPane pane = new JScrollPane(area);
        pane.setBorder(BorderFactory.createLineBorder(new Color(0xCBD5E1), 1, true));
        return pane;
    }
}
