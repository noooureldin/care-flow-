package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.dto.TestForm;
import com.careflow.facade.ConsultationOperations;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.support.Inputs;
import com.careflow.gui.support.UiResults;
import com.careflow.model.TestRequest;
import com.careflow.util.Result;

import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** The tests requested during a consultation, with a small form to request another. */
final class TestsPanel extends JPanel {

    private final DataTable<TestRequest> tests;

    /**
     * @param consultationId the consultation being edited, read when a test is requested
     * @param money          formats a price with the hospital's currency
     * @param onRequested    called after a test was added, so the screen can reload
     */
    TestsPanel(ConsultationOperations hospital, Supplier<String> consultationId,
               Function<BigDecimal, String> money, Runnable onRequested) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        tests = new DataTable<>(
                new DataTable.Column<>("Test", TestRequest::name, 260),
                new DataTable.Column<>("Price", t -> money.apply(t.price()), 100));
        JTextField name = Fields.text(18);
        JTextField price = Fields.text(8);
        AppButton request = AppButton.primary("Request test");
        request.addActionListener(e -> {
            Inputs in = new Inputs();
            TestForm form = new TestForm(name.getText(), in.decimal("Price", price.getText()));
            Result<?> result = in.hasProblems() ? Result.fail(in.problems())
                    : hospital.requestTest(consultationId.get(), form);
            if (UiResults.report(this, result, Messages.get("tests-panel.test-requested"))) {
                name.setText("");
                price.setText("");
                onRequested.run();
            }
        });
        JPanel entry = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        entry.setOpaque(false);
        entry.add(Fields.labelled("Test name", name));
        entry.add(Fields.labelled("Price", price));
        JPanel button = new JPanel(new BorderLayout());
        button.setOpaque(false);
        button.add(request, BorderLayout.SOUTH);
        entry.add(button);
        add(entry, BorderLayout.NORTH);
        add(tests.component(), BorderLayout.CENTER);
    }

    void show(List<TestRequest> requested) {
        tests.setRows(requested);
    }
}
