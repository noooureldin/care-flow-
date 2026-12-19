package com.careflow.event;

/** Observer: something that wants to be told when data of interest changes. */
@FunctionalInterface
public interface HospitalListener {

    void onEvent(HospitalEvent event);
}
