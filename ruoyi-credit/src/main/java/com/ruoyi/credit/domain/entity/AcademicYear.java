package com.ruoyi.credit.domain.entity;

import java.time.LocalDate;
import java.time.Month;

public record AcademicYear(LocalDate startDate, LocalDate endDate) {

    public static AcademicYear previous(LocalDate submissionStart) {
        int currentStartYear = submissionStart.getYear();
        if (submissionStart.getMonth().getValue() < Month.SEPTEMBER.getValue()) {
            currentStartYear--;
        }
        return new AcademicYear(LocalDate.of(currentStartYear - 1, Month.SEPTEMBER, 1),
                LocalDate.of(currentStartYear, Month.JULY, 31));
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }
}
