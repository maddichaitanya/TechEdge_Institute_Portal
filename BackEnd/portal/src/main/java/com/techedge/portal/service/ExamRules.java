package com.techedge.portal.service;

import com.techedge.portal.entity.EnrollmentStatus;

import java.util.List;

public final class ExamRules {
    public static final List<EnrollmentStatus> ELIGIBLE_STATUSES =
            List.of(EnrollmentStatus.ACTIVE,EnrollmentStatus.COMPLETED);

    private ExamRules() { }
}
