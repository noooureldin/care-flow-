package com.careflow.gui.components;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

/** Tab strip made of buttons (the selected one filled), with one page shown at a time. */
public class SegmentedTabs extends JPanel {

    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private final JPanel strip = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final List<AppButton> buttons = new ArrayList<>();
    private final List<String> names = new ArrayList<>();

    public SegmentedTabs() {
        super(new BorderLayout(0, 14));
        strip.setOpaque(false);
        pages.setOpaque(false);
        add(strip, BorderLayout.NORTH);
        add(pages, BorderLayout.CENTER);
        setOpaque(false);
    }

    public SegmentedTabs addTab(String name, Component page) {
        AppButton button = AppButton.secondary(name);
        button.addActionListener(e -> select(name));
        buttons.add(button);
        names.add(name);
        strip.add(button);
        pages.add(page, name);
        if (names.size() == 1) {
            select(name);
        }
        return this;
    }

    public void select(String name) {
        cards.show(pages, name);
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setStyleSelected(names.get(i).equals(name));
        }
    }
}
