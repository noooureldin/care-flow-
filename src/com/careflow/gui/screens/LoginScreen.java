package com.careflow.gui.screens;

import com.careflow.app.Application;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.Icons;
import com.careflow.gui.theme.Theme;
import com.careflow.model.User;
import com.careflow.util.Result;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.function.Consumer;

/** Sign-in page: a brand panel on the left and a credentials card on the right. */
public class LoginScreen extends JPanel {

    private static final int FORM_WIDTH = 380;

    private final JTextField username = Fields.text(20);
    private final JPasswordField password = Fields.revealablePassword(20);
    private final JLabel problem = new JLabel(" ");

    public LoginScreen(Application app, Consumer<User> onSignedIn) {
        super(new BorderLayout());
        add(new BrandPanel(app.hospital().hospitalName()), BorderLayout.WEST);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Theme.BACKGROUND);
        right.add(card(onSignedIn, app));
        add(right, BorderLayout.CENTER);
    }

    private JPanel card(Consumer<User> onSignedIn, Application app) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                for (int i = 6; i >= 1; i--) {
                    g2.setColor(new Color(18, 57, 94, 3));
                    g2.fillRoundRect(i - 2, i, getWidth() - 2 * i + 4, getHeight() - 2 * i + 6, 28 + i, 28 + i);
                }
                g2.setColor(Theme.SURFACE);
                g2.fillRoundRect(6, 4, getWidth() - 12, getHeight() - 12, 26, 26);
                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(6, 4, getWidth() - 13, getHeight() - 13, 26, 26);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(40, 46, 34, 46));

        JLabel hello = new JLabel("Welcome back");
        hello.setFont(Theme.TITLE.deriveFont(28f));
        hello.setForeground(Theme.HEADLINE);
        JLabel sub = Fields.muted("Sign in with your hospital account to continue");
        sub.setFont(Theme.BODY);

        problem.setFont(Theme.SMALL);
        problem.setForeground(Theme.DANGER);
        AppButton signIn = AppButton.primary("Sign in");
        signIn.setPreferredSize(new Dimension(FORM_WIDTH, 46));
        signIn.setMaximumSize(new Dimension(FORM_WIDTH, 46));

        for (JComponent c : new JComponent[]{hello, sub, problem, signIn}) {
            c.setAlignmentX(0f);
        }
        card.add(hello);
        card.add(Box.createVerticalStrut(6));
        card.add(sub);
        card.add(Box.createVerticalStrut(28));
        card.add(labelled("Username", username));
        card.add(Box.createVerticalStrut(16));
        card.add(labelled("Password", password));
        card.add(Box.createVerticalStrut(6));
        card.add(Box.createVerticalStrut(8));
        card.add(problem);
        card.add(Box.createVerticalStrut(10));
        card.add(signIn);
        card.setPreferredSize(new Dimension(FORM_WIDTH + 92 + 12, 440));

        Runnable submit = () -> {
            Result<User> result = app.hospital().login(username.getText(), new String(password.getPassword()));
            if (result.isOk()) {
                problem.setText(" ");
                password.setText("");
                onSignedIn.accept(result.get());
            } else {
                problem.setText(result.message());
            }
        };
        signIn.addActionListener(e -> submit.run());
        password.addActionListener(e -> submit.run());
        username.addActionListener(e -> password.requestFocusInWindow());
        return card;
    }

    private static JPanel labelled(String caption, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel label = Fields.caption(caption);
        label.setFont(Theme.BOLD);
        label.setForeground(Theme.HEADLINE);
        p.add(label, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(FORM_WIDTH, 72));
        return p;
    }

    /** Deep blue panel with the logo, a headline and three things the system does. */
    private static final class BrandPanel extends JPanel {
        private final String hospitalName;

        BrandPanel(String hospitalName) {
            this.hospitalName = hospitalName;
            setPreferredSize(new Dimension(520, 0));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, new Color(0x0B2340), w, h, new Color(0x0F6F78)));
            g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fillOval(-120, h - 260, 380, 380);
            g2.fillOval(w - 170, -90, 300, 300);
            g2.setColor(new Color(255, 255, 255, 10));
            g2.fillOval(w - 260, h - 330, 420, 420);

            int x = 64;
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(x, 70, 52, 52, 16, 16);
            Icons.paint(g2, Icons.Name.PLUS, x + 10, 80, 32, Color.WHITE, 2.4f);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.TITLE.deriveFont(30f));
            g2.drawString("CareFlow", x + 68, 104);
            g2.setColor(new Color(0xA9C3DC));
            g2.setFont(Theme.SMALL_BOLD.deriveFont(11f));
            g2.drawString("HOSPITAL SYSTEM", x + 70, 120);

            int y = h / 2 - 150;
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.TITLE.deriveFont(36f));
            g2.drawString("Care that moves", x, y);
            g2.drawString("at the pace of", x, y + 46);
            g2.drawString("your patients.", x, y + 92);

            String[][] points = {
                    {"Everyone sees what their role needs", "SHIELD"},
                    {"Live queue from check-in to consultation", "LIST"},
                    {"Prescriptions, stock and billing in one flow", "DOLLAR"}};
            int py = y + 160;
            for (String[] point : points) {
                g2.setColor(new Color(255, 255, 255, 30));
                g2.fillRoundRect(x, py, 40, 40, 12, 12);
                Icons.paint(g2, Icons.Name.valueOf(point[1]), x + 9, py + 9, 22, Color.WHITE, 1.8f);
                g2.setColor(new Color(0xDCE9F5));
                g2.setFont(Theme.BODY.deriveFont(15f));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(point[0], x + 56, py + (40 - fm.getHeight()) / 2 + fm.getAscent());
                py += 58;
            }
            g2.setColor(new Color(0x8FB4D3));
            g2.setFont(Theme.SMALL);
            g2.drawString(hospitalName, x, h - 44);
            g2.dispose();
        }
    }
}
