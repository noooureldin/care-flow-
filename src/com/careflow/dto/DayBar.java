package com.careflow.dto;

/** One bar of a chart: a label with a total and the part of it that is completed. */
public record DayBar(String label, int total, int completed) {
}
