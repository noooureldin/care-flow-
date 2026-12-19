package com.careflow.gui.components;

import com.careflow.gui.presenter.Pagination;
import com.careflow.gui.theme.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.function.IntConsumer;

/** The footer of a paged list: "Showing 1-10 of 42 patients", previous/next arrows and "Page 1 of 5". */
public class PageBar extends JPanel {

    private final String noun;
    private final Pagination pagination;
    private final JLabel showing = new JLabel();
    private final JLabel page = new JLabel();
    private final AppButton previous = AppButton.iconOnly(Icons.Name.ARROW_LEFT, "Previous page");
    private final AppButton next = AppButton.iconOnly(Icons.Name.ARROW_RIGHT, "Next page");
    private IntConsumer onPage = p -> { };

    public PageBar(String noun, int pageSize) {
        super(new BorderLayout());
        this.noun = noun;
        this.pagination = new Pagination(pageSize);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 0));
        showing.setFont(Theme.SMALL);
        showing.setForeground(Theme.MUTED);
        page.setFont(Theme.BOLD);
        page.setForeground(Theme.HEADLINE);
        previous.addActionListener(e -> go(pagination.current() - 1));
        next.addActionListener(e -> go(pagination.current() + 1));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(previous);
        right.add(page);
        right.add(next);
        add(showing, BorderLayout.WEST);
        add(right, BorderLayout.EAST);
        update(0, 0);
    }

    public void onPage(IntConsumer listener) {
        this.onPage = listener;
    }

    public int pageSize() {
        return pagination.pageSize();
    }

    /** The rows of the current page. */
    public <T> java.util.List<T> slice(java.util.List<T> items) {
        return pagination.slice(items);
    }

    public int currentPage() {
        return pagination.current();
    }

    /** Refreshes the labels for the given page (0-based) of a list with {@code totalItems} items. */
    public void update(int pageIndex, int totalItems) {
        pagination.show(pageIndex, totalItems);
        showing.setText("Showing " + pagination.firstShown() + "\u2013" + pagination.lastShown()
                + " of " + totalItems + " " + noun);
        page.setText("Page " + (pagination.current() + 1) + " of " + pagination.pages());
        previous.setEnabled(pagination.hasPrevious());
        next.setEnabled(pagination.hasNext());
    }

    private void go(int target) {
        if (pagination.exists(target)) {
            onPage.accept(target);
        }
    }
}
