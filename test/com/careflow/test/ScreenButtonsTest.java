package com.careflow.test;

import com.careflow.app.Application;
import com.careflow.gui.screens.AppointmentsScreen;
import com.careflow.gui.screens.ConsultationScreen;
import com.careflow.gui.screens.PatientsScreen;
import com.careflow.gui.screens.PharmacyScreen;
import com.careflow.gui.screens.QueueScreen;
import com.careflow.gui.theme.Theme;
import com.careflow.model.Doctor;
import com.careflow.model.Priority;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Presses the real buttons on the real screens and checks what happens: the
 * right dialog opens for the role that owns the action, and a role that does
 * not own it is told so instead of being ignored. Needs a display, so it is
 * skipped on a machine without one (test.sh starts a virtual one when it can).
 */
public class ScreenButtonsTest {

    private static boolean noDisplay() {
        return GraphicsEnvironment.isHeadless();
    }

    private static void collect(Component c, List<JButton> into) {
        if (c instanceof JButton b && b.getText() != null) {
            into.add(b);
        }
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) {
                collect(child, into);
            }
        }
    }

    /** Signs in, builds the screen, presses the button and returns the title of the dialog that opened, or null. */
    private static String press(String user, Function<Application, Component> screen, String button) throws Exception {
        Application app = new Fixture().app;
        Check.ok(app.hospital().login(user, "careflow1"));
        return press(app, screen, button);
    }

    private static String press(Application app, Function<Application, Component> screen, String button) throws Exception {
        Component[] built = new Component[1];
        SwingUtilities.invokeAndWait(() -> {
            Theme.install();
            built[0] = screen.apply(app);
            if (built[0] instanceof com.careflow.gui.support.Screen shown) {
                shown.reload();
            }
        });
        List<JButton> buttons = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> collect(built[0], buttons));
        JButton target = buttons.stream().filter(b -> b.getText().equals(button)).findFirst()
                .orElseThrow(() -> new AssertionError("no button named " + button));
        SwingUtilities.invokeLater(target::doClick);
        String title = null;
        for (int i = 0; i < 40 && title == null; i++) {
            Thread.sleep(50);
            for (Window w : Window.getWindows()) {
                if (w.isShowing() && w instanceof javax.swing.JDialog d) {
                    title = d.getTitle();
                }
            }
        }
        SwingUtilities.invokeAndWait(() -> {
            for (Window w : Window.getWindows()) {
                w.dispose();
            }
        });
        return title;
    }

    @Test
    public void receptionOpensTheRegistrationBookingAndCheckInDialogs() throws Exception {
        if (noDisplay()) {
            return;
        }
        Check.equal("Register patient", press("reception", PatientsScreen::new, "New patient"));
        Check.equal("Book appointment", press("reception", AppointmentsScreen::new, "Book appointment"));
        Check.equal("Check in patient", press("reception", QueueScreen::new, "Check in patient"));
    }

    @Test
    public void pharmacistOpensNewMedicationAndStockNeedsASelectedMedication() throws Exception {
        if (noDisplay()) {
            return;
        }
        Check.equal("New medication", press("pharmacist", PharmacyScreen::new, "New medication"));
        Check.equal(null, press("pharmacist", PharmacyScreen::new, "Add Stock"));
    }

    @Test
    public void aRoleWithoutTheRightIsToldWhichRoleOwnsTheAction() throws Exception {
        if (noDisplay()) {
            return;
        }
        Check.equal("Not available for your role", press("admin", PatientsScreen::new, "New patient"));
        Check.equal("Not available for your role", press("admin", AppointmentsScreen::new, "Book appointment"));
        Check.equal("Not available for your role", press("pharmacist", PatientsScreen::new, "New patient"));
    }

    @Test
    public void completingAVisitAsksForConfirmationFirst() throws Exception {
        if (noDisplay()) {
            return;
        }
        Fixture f = new Fixture().signIn("reception");
        Doctor ahmed = f.doctorNamed("Ahmed");
        String appointment = f.hospital.appointments(f.today(), f.today(), ahmed.id()).get().get(0).appointment().id();
        Check.ok(f.hospital.checkIn(appointment, Priority.NORMAL));
        f.signIn("ahmed.hassan");
        Check.ok(f.hospital.startConsultation(Check.ok(f.hospital.callNext(ahmed.id())).id()));
        Check.equal("Complete consultation", press(f.app, ConsultationScreen::new, "Complete Visit"));
    }
}
