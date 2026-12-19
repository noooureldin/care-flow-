package com.careflow.test;

import com.careflow.dto.AppointmentView;
import com.careflow.dto.SlotView;
import com.careflow.gui.components.ScheduleGrid;
import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;

import javax.swing.SwingUtilities;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class ScheduleGridTest {

    @Test
    public void overlappingAppointmentsHaveSeparateClickableLanes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LocalDate day = LocalDate.of(2026, 12, 21);
            AppointmentView first = appointment("A-1", "Doctor One", day);
            AppointmentView second = appointment("A-2", "Doctor Two", day);
            ScheduleGrid grid = new ScheduleGrid();
            grid.setColumns(List.of(new ScheduleGrid.Column("MON", "21 Dec", false, false, List.of(
                    new SlotView(LocalTime.of(9, 0), LocalTime.of(10, 0), false, false, first),
                    new SlotView(LocalTime.of(9, 0), LocalTime.of(10, 0), false, false, second)
            ), day, true)), List.of());
            grid.setSize(400, 180);

            AtomicReference<String> clicked = new AtomicReference<>();
            grid.onCellClick((column, slot) -> clicked.set(slot.occupant().appointment().id()));
            grid.dispatchEvent(click(grid, 100, 80));
            Check.equal("A-1", clicked.get());
            grid.dispatchEvent(click(grid, 280, 80));
            Check.equal("A-2", clicked.get());
        });
    }

    private static AppointmentView appointment(String id, String doctor, LocalDate day) {
        Appointment appointment = new Appointment(id, "P-" + id, doctor, day, LocalTime.of(9, 0), 60,
                AppointmentStatus.BOOKED, "", LocalDateTime.of(day, LocalTime.of(8, 0)));
        return new AppointmentView(appointment, "Patient " + id, doctor, "Department");
    }

    private static MouseEvent click(ScheduleGrid grid, int x, int y) {
        return new MouseEvent(grid, MouseEvent.MOUSE_CLICKED, 1, 0, x, y, 1, false);
    }
}
