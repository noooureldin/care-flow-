package com.careflow.dto;

public record ConsultationForm(String symptoms, VitalsInput vitals, String diagnosis, String notes) {
}
