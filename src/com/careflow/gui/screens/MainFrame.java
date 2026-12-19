package com.careflow.gui.screens;

import com.careflow.app.Application;
import com.careflow.gui.components.Icons;
import com.careflow.gui.support.Screen;
import com.careflow.gui.theme.Theme;
import com.careflow.model.Role;
import com.careflow.model.User;
import com.careflow.util.DisplayNames;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** The application window: sign-in first, then sidebar navigation, a title bar and the screen of the chosen page. */
public class MainFrame extends JFrame {

    private static final String LOGIN = "login";
    private static final String APP = "app";

    private final Application app;
    private final CardLayout rootLayout = new CardLayout();
    private final JPanel root = new JPanel(rootLayout);
    private final LoginScreen login;
    private final JPanel workspace = new JPanel(new BorderLayout());

    private final CardLayout pages = new CardLayout();
    private final JPanel pageHost = new JPanel(pages);
    private final JPanel sidebar = new JPanel();
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel();
    private final Map<String, Screen> openedScreens = new HashMap<>();
    private final Map<String, NavButton> buttons = new LinkedHashMap<>();

    public MainFrame(Application app) {
        super("CareFlow");
        this.app = app;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1400, 860);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);

        login = new LoginScreen(app, this::enter);
        pageHost.setBackground(Theme.BACKGROUND);
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(256, 0));

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.BACKGROUND);
        right.add(titleBar(), BorderLayout.NORTH);
        right.add(pageHost, BorderLayout.CENTER);
        workspace.add(sidebar, BorderLayout.WEST);
        workspace.add(right, BorderLayout.CENTER);

        root.add(login, LOGIN);
        root.add(workspace, APP);
        setContentPane(root);
        rootLayout.show(root, LOGIN);
    }

    private JPanel titleBar() {
        JPanel bar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.BORDER);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createEmptyBorder(14, 32, 14, 32));
        pageTitle.setFont(Theme.TITLE.deriveFont(26f));
        pageTitle.setForeground(Theme.HEADLINE);
        pageSubtitle.setFont(Theme.SMALL.deriveFont(13f));
        pageSubtitle.setForeground(Theme.MUTED);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(pageTitle);
        texts.add(pageSubtitle);
        bar.add(texts, BorderLayout.WEST);
        JPanel status = new JPanel(new java.awt.GridBagLayout());
        status.setOpaque(false);
        status.add(new OnlinePill());
        bar.add(status, BorderLayout.EAST);
        return bar;
    }

    private void enter(User user) {
        openedScreens.clear();
        buttons.clear();
        pageHost.removeAll();
        sidebar.removeAll();
        buildSidebar(user);
        String first = null;
        for (Navigation.Item item : Navigation.items()) {
            if (first == null && app.hospital().can(item.permission())) {
                first = item.label();
            }
        }
        rootLayout.show(root, APP);
        if (first != null) {
            open(first);
        }
        revalidate();
        repaint();
    }

    private void buildSidebar(User user) {
        sidebar.add(new Brand());
        sidebar.add(Box.createVerticalStrut(8));
        for (Navigation.Item item : Navigation.items()) {
            if (!app.hospital().can(item.permission())) {
                continue;
            }
            NavButton button = new NavButton(item.label(), item.icon());
            button.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    open(item.label());
                }
            });
            buttons.put(item.label(), button);
            sidebar.add(button);
        }
        sidebar.add(Box.createVerticalGlue());
        String name = user.role() == Role.DOCTOR ? DisplayNames.doctor(user.fullName()) : user.fullName();
        UserCard card = new UserCard(name, user.role().label(), DisplayNames.initials(user.fullName()), () -> {
            app.hospital().logout();
            rootLayout.show(root, LOGIN);
        });
        sidebar.add(card);
        sidebar.add(Box.createVerticalStrut(18));
    }

    private void open(String label) {
        Screen screen = openedScreens.get(label);
        Navigation.Item chosen = null;
        for (Navigation.Item item : Navigation.items()) {
            if (item.label().equals(label)) {
                chosen = item;
            }
        }
        if (screen == null && chosen != null) {
            screen = chosen.factory().apply(app);
            openedScreens.put(label, screen);
            pageHost.add(screen, label);
        }
        if (chosen != null) {
            pageTitle.setText(chosen.title());
            pageSubtitle.setText("Hospital operations • " + app.hospital().hospitalName());
        }
        screen.reload();
        pages.show(pageHost, label);
        buttons.forEach((key, button) -> button.setActive(key.equals(label)));
    }

    /** The logo block at the top of the sidebar. */
    private static final class Brand extends JComponent {
        Brand() {
            setAlignmentX(0f);
            setPreferredSize(new Dimension(256, 92));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(24, 26, 44, 44, 14, 14);
            Icons.paint(g2, Icons.Name.PLUS, 32, 34, 28, Color.WHITE, 2f);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.TITLE.deriveFont(24f));
            g2.drawString("CareFlow", 80, 50);
            g2.setColor(new Color(0xA9C3DC));
            g2.setFont(Theme.SMALL_BOLD.deriveFont(10.5f));
            g2.drawString("HOSPITAL SYSTEM", 81, 66);
            g2.dispose();
        }
    }

    /** The "Online" status pill of the title bar. */
    private static final class OnlinePill extends JComponent {
        OnlinePill() {
            setPreferredSize(new Dimension(120, 38));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(new Color(0xEAF1F8));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(Theme.SUCCESS);
            g2.fillOval(18, getHeight() / 2 - 5, 10, 10);
            g2.setFont(Theme.BOLD.deriveFont(14f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("Online", 38, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** The signed-in user at the bottom of the sidebar, with a sign-out button. */
    private static final class UserCard extends JComponent {
        private final String name;
        private final String role;
        private final String initials;

        UserCard(String name, String role, String initials, Runnable signOut) {
            this.name = name;
            this.role = role;
            this.initials = initials;
            setAlignmentX(0f);
            setPreferredSize(new Dimension(256, 68));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
            setToolTipText("Click the arrow to sign out");
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getX() > getWidth() - 64) {
                        signOut.run();
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(new Color(0x173B60));
            g2.fillRoundRect(18, 0, getWidth() - 36, getHeight(), 18, 18);
            g2.setColor(new Color(0x7DB7D3));
            g2.fillOval(30, 14, 40, 40);
            g2.setColor(Theme.SIDEBAR);
            g2.setFont(Theme.BOLD.deriveFont(14f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(initials, 50 - fm.stringWidth(initials) / 2, 39);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.BOLD.deriveFont(13f));
            int room = getWidth() - 82 - 52;
            String shown = name;
            FontMetrics nameMetrics = g2.getFontMetrics();
            while (shown.length() > 3 && nameMetrics.stringWidth(shown) > room) {
                shown = shown.substring(0, shown.length() - 2).trim() + "\u2026";
            }
            g2.drawString(shown, 82, 31);
            g2.setColor(new Color(0xA9C3DC));
            g2.setFont(Theme.SMALL);
            g2.drawString(role, 82, 49);
            Icons.paint(g2, Icons.Name.LOGOUT, getWidth() - 46, 23, 20, new Color(0xA9C3DC), 1.8f);
            g2.dispose();
        }
    }

    private static final class NavButton extends JComponent {
        private final String label;
        private final Icons.Name icon;
        private boolean active;
        private boolean hover;

        NavButton(String label, Icons.Name icon) {
            this.label = label;
            this.icon = icon;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(0f);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
            setPreferredSize(new Dimension(256, 52));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        void setActive(boolean value) {
            this.active = value;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            if (active || hover) {
                g2.setColor(active ? Theme.SIDEBAR_HOVER : new Color(0x143556));
                g2.fillRoundRect(16, 4, getWidth() - 32, getHeight() - 8, 16, 16);
            }
            if (active) {
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(12, 12, 5, getHeight() - 24, 5, 5);
            }
            Color tone = active ? Color.WHITE : Theme.SIDEBAR_TEXT;
            Icons.paint(g2, icon, 34, (getHeight() - 20) / 2, 20, tone, 1.8f);
            g2.setFont(active ? Theme.BOLD.deriveFont(15f) : Theme.BODY.deriveFont(15f));
            g2.setColor(tone);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, 68, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
