package com.careflow.gui.support;

import com.careflow.gui.components.FormDialog;
import com.careflow.gui.components.Toast;
import com.careflow.util.Result;

import java.awt.Component;

/** One consistent way to tell the user how an operation ended. */
public final class UiResults {

    private UiResults() {
    }

    /** Shows a confirmation on success or the reasons on failure. @return true on success */
    public static boolean report(Component where, Result<?> result, String successMessage) {
        if (result.isOk()) {
            if (successMessage != null) {
                Toast.success(where, successMessage);
            }
            return true;
        }
        if (result.errors().size() == 1) {
            Toast.error(where, result.errors().get(0));
        } else {
            FormDialog.inform(where, "Cannot continue", String.join("\n", result.errors()));
        }
        return false;
    }
}
