package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.app.Application;
import com.careflow.dto.LineAvailability;
import com.careflow.dto.MedicationForm;
import com.careflow.dto.PrescriptionView;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.components.SegmentedTabs;
import com.careflow.gui.components.Tone;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.Inputs;
import com.careflow.gui.support.Screen;
import com.careflow.gui.support.SimpleDocumentListener;
import com.careflow.gui.support.UiResults;
import com.careflow.model.Medication;
import com.careflow.model.PrescriptionStatus;
import com.careflow.security.Permission;
import com.careflow.util.Money;
import com.careflow.util.Result;

import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pharmacy: prescriptions waiting to be dispensed, and the medication inventory. */
public class PharmacyScreen extends Screen {

    private final DataTable<PrescriptionView> prescriptions = new DataTable<>(
            new DataTable.Column<>("Prescription", v -> v.prescription().id(), 100),
            new DataTable.Column<>("Patient", PrescriptionView::patientName, 170),
            new DataTable.Column<>("Doctor", PrescriptionView::doctorName, 150),
            new DataTable.Column<>("Written", v -> Formats.dateTime(v.prescription().createdAt()), 140),
            new DataTable.Column<>("Status", v -> new Chip(v.prescription().status().label(), statusTone(v.prescription().status())), 140));
    private final DataTable<LineAvailability> lineTable = new DataTable<>(
            new DataTable.Column<>("Medication", l -> l.item().medicationName(), 190),
            new DataTable.Column<>("Dosage", l -> l.item().dosage() + ", " + l.item().timesPerDay() + "x/day, "
                    + l.item().durationDays() + " days", 220),
            new DataTable.Column<>("Prescribed", l -> String.valueOf(l.item().quantity()), 80),
            new DataTable.Column<>("Given", l -> String.valueOf(l.item().dispensed()), 60),
            new DataTable.Column<>("In stock", l -> String.valueOf(l.inStock()), 70),
            new DataTable.Column<>("Can give now", l -> new Chip(String.valueOf(l.dispensableNow()),
                    l.fullyAvailable() ? Tone.SUCCESS : l.dispensableNow() > 0 ? Tone.WARNING : Tone.DANGER), 110));
    private final DataTable<Medication> inventory = new DataTable<>(
            new DataTable.Column<>("Medication", Medication::name, 220),
            new DataTable.Column<>("Category", Medication::category, 140),
            new DataTable.Column<>("Stock", m -> String.valueOf(m.stock()), 70),
            new DataTable.Column<>("Reorder at", m -> String.valueOf(m.reorderLevel()), 80),
            new DataTable.Column<>("Unit price", m -> Money.format(m.unitPrice(), hospital.currency()), 100),
            new DataTable.Column<>("Status", m -> new Chip(m.level().label(), Formats.tone(m.level())), 120));
    private final AppButton dispense = AppButton.primary("Dispense available items");
    private final AppButton reject = AppButton.danger("Reject");
    private final JTextField find = Fields.search("Search medications by name or category", 24);
    private final AppButton addMed = AppButton.secondary("New medication").withIcon(com.careflow.gui.components.Icons.Name.PLUS);
    private final AppButton editMed = AppButton.secondary("Edit");
    private final AppButton addStock = AppButton.primary("Add Stock").withIcon(com.careflow.gui.components.Icons.Name.PLUS);

    public PharmacyScreen(Application app) {
        super(app, EventType.PHARMACY, EventType.CONSULTATIONS);
        applyRolePermissions();

        SegmentedTabs tabs = new SegmentedTabs();
        tabs.addTab("Inventory", inventoryPage());
        if (hospital.can(Permission.PHARMACY_DISPENSE) || hospital.can(Permission.PHARMACY_VIEW)) {
            tabs.addTab("Prescriptions", prescriptionsPage());
        }
        add(tabs, BorderLayout.CENTER);

        wireActions();
    }

    private void applyRolePermissions() {
        boolean dispensing = hospital.can(Permission.PHARMACY_DISPENSE);
        boolean manage = hospital.can(Permission.INVENTORY_MANAGE);
        dispense.availableTo(dispensing, "Pharmacist");
        reject.availableTo(dispensing, "Pharmacist");
        addMed.availableTo(manage, "Pharmacist");
        editMed.availableTo(manage, "Pharmacist");
        addStock.availableTo(manage, "Pharmacist");
    }

    private JPanel prescriptionsPage() {
        JPanel queueTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        queueTop.setOpaque(false);
        queueTop.add(reject);
        queueTop.add(dispense);
        Card list = new Card(new BorderLayout(0, 10), 16);
        list.add(Fields.heading("Prescriptions"), BorderLayout.NORTH);
        list.add(prescriptions.component(), BorderLayout.CENTER);
        Card detail = new Card(new BorderLayout(0, 10), 16);
        detail.add(Fields.heading("Items"), BorderLayout.NORTH);
        detail.add(lineTable.component(), BorderLayout.CENTER);
        detail.add(queueTop, BorderLayout.SOUTH);
        JPanel prescriptionPage = new JPanel(new GridLayout(2, 1, 0, 16));
        prescriptionPage.setOpaque(false);
        prescriptionPage.add(list);
        prescriptionPage.add(detail);
        return prescriptionPage;
    }

    private Card inventoryPage() {
        find.getDocument().addDocumentListener((SimpleDocumentListener) this::reloadInventory);
        JPanel invTools = new JPanel(new BorderLayout(8, 0));
        invTools.setOpaque(false);
        invTools.add(find, BorderLayout.CENTER);
        JPanel invButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        invButtons.setOpaque(false);
        invButtons.add(editMed);
        invButtons.add(addMed);
        invButtons.add(addStock);
        invTools.add(invButtons, BorderLayout.EAST);
        Card inv = new Card(new BorderLayout(0, 12), 16);
        inv.add(invTools, BorderLayout.NORTH);
        inv.add(inventory.component(), BorderLayout.CENTER);
        return inv;
    }

    private void wireActions() {
        boolean manage = hospital.can(Permission.INVENTORY_MANAGE);
        prescriptions.onSelect(sel -> showLines(sel));
        lineTable.onSelect(sel -> { });
        dispense.addActionListener(e -> prescriptions.selected().ifPresent(this::dispenseNow));
        reject.addActionListener(e -> prescriptions.selected().ifPresent(this::rejectPrescription));
        addMed.addActionListener(e -> {
            if (medicationDialog(Optional.empty())) {
                reload();
            }
        });
        editMed.addActionListener(e -> inventory.selected().ifPresent(m -> {
            if (medicationDialog(Optional.of(m))) {
                reload();
            }
        }));
        addStock.addActionListener(e -> inventory.selected().ifPresent(this::stockDialog));
        inventory.onSelect(sel -> {
            editMed.setEnabled(manage && sel.isPresent());
            addStock.setEnabled(manage && sel.isPresent());
        });
        if (manage) {
            addStock.setToolTipText("Select a medication first");
            editMed.setToolTipText("Select a medication first");
        }
        editMed.setEnabled(false);
        addStock.setEnabled(false);
        dispense.setEnabled(false);
        reject.setEnabled(false);
    }

    private static Tone statusTone(PrescriptionStatus s) {
        return switch (s) {
            case PENDING -> Tone.WARNING;
            case PARTIALLY_DISPENSED -> Tone.INFO;
            case DISPENSED -> Tone.SUCCESS;
            case REJECTED -> Tone.DANGER;
        };
    }

    private void showLines(Optional<PrescriptionView> selection) {
        lineTable.setRows(selection.map(PrescriptionView::lines).orElse(List.of()));
        boolean open = selection.map(v -> v.prescription().status().awaitsDispensing()).orElse(false);
        dispense.setEnabled(open && hospital.can(Permission.PHARMACY_DISPENSE));
        reject.setEnabled(open && hospital.can(Permission.PHARMACY_DISPENSE));
    }

    private void dispenseNow(PrescriptionView view) {
        Map<String, Integer> quantities = new LinkedHashMap<>();
        StringBuilder summary = new StringBuilder();
        for (LineAvailability l : view.lines()) {
            if (l.dispensableNow() > 0) {
                quantities.put(l.item().medicationId(), l.dispensableNow());
                summary.append(l.item().medicationName()).append(": ").append(l.dispensableNow()).append("<br>");
            }
        }
        if (quantities.isEmpty()) {
            UiResults.report(this, Result.fail(Messages.get("pharmacy-screen.nothing-from-this-prescription-is")), null);
            return;
        }
        if (FormDialog.confirm(this, "Dispense", "Hand over to <b>" + view.patientName() + "</b>:<br>" + summary
                + "The medication is added to the patient's invoice.", "Dispense")) {
            if (UiResults.report(this, hospital.dispense(view.prescription().id(), quantities), Messages.get("pharmacy-screen.medication-dispensed"))) {
                reload();
            }
        }
    }

    private void rejectPrescription(PrescriptionView view) {
        JTextField reason = Fields.text(24);
        Fields.Form form = new Fields.Form().add("Reason for rejecting", reason);
        form.setPreferredSize(new Dimension(420, 80));
        if (FormDialog.show(this, "Reject prescription", "Reject", form, () -> {
            Result<?> r = hospital.rejectPrescription(view.prescription().id(), reason.getText());
            if (r.isOk()) {
                UiResults.report(this, r, Messages.get("pharmacy-screen.prescription-rejected"));
            }
            return r;
        })) {
            reload();
        }
    }

    private boolean medicationDialog(Optional<Medication> existing) {
        Medication m = existing.orElse(null);
        JTextField name = Fields.text(20);
        JTextField category = Fields.text(10);
        JTextField stock = Fields.text(6);
        JTextField reorder = Fields.text(6);
        JTextField price = Fields.text(8);
        if (m != null) {
            name.setText(m.name());
            category.setText(m.category());
            stock.setText(String.valueOf(m.stock()));
            reorder.setText(String.valueOf(m.reorderLevel()));
            price.setText(m.unitPrice().toPlainString());
        }
        Fields.Form form = new Fields.Form()
                .addPair("Name", name, "Category", category)
                .addPair("Stock", stock, "Reorder level", reorder)
                .add("Unit price", price);
        form.setPreferredSize(new Dimension(460, 230));
        return FormDialog.show(this, m == null ? "New medication" : "Edit medication", m == null ? "Add" : "Save", form, () -> {
            Inputs in = new Inputs();
            MedicationForm data = new MedicationForm(name.getText(), category.getText(), in.integer("Stock", stock.getText()),
                    in.integer("Reorder level", reorder.getText()), in.decimal("Unit price", price.getText()));
            if (in.hasProblems()) {
                return Result.fail(in.problems());
            }
            Result<Medication> r = m == null ? hospital.addMedication(data) : hospital.updateMedication(m.id(), data);
            if (r.isOk()) {
                UiResults.report(this, r, m == null ? Messages.get("pharmacy-screen.medication-added") : Messages.get("pharmacy-screen.medication-updated"));
            }
            return r;
        });
    }

    private void stockDialog(Medication m) {
        JTextField amount = Fields.text(8);
        Fields.Form form = new Fields.Form().add("Units received for " + m.name(), amount);
        form.setPreferredSize(new Dimension(380, 80));
        if (FormDialog.show(this, "Add stock", "Add", form, () -> {
            Inputs in = new Inputs();
            Integer quantity = in.integer("Quantity", amount.getText());
            if (in.hasProblems()) {
                return Result.fail(in.problems());
            }
            Result<?> r = hospital.addStock(m.id(), quantity);
            if (r.isOk()) {
                UiResults.report(this, r, Messages.get("pharmacy-screen.stock-updated"));
            }
            return r;
        })) {
            reload();
        }
    }

    private void reloadInventory() {
        hospital.medications(find.getText()).ifOk(inventory::setRows);
    }

    @Override
    public void reload() {
        reloadInventory();
        if (hospital.can(Permission.PHARMACY_VIEW)) {
            hospital.pendingPrescriptions().ifOk(prescriptions::setRows);
        }
    }
}
