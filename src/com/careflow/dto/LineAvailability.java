package com.careflow.dto;

import com.careflow.model.PrescriptionItem;

/** How much of one prescribed line the pharmacy can hand out right now. */
public record LineAvailability(PrescriptionItem item, int inStock, int dispensableNow) {

    public boolean fullyAvailable() {
        return dispensableNow >= item.remaining();
    }
}
