package com.example.healthtech;

public final class TenantPolicyTest {
    public static void main(String[] args) {
        AppointmentWorkflow workflow = new AppointmentWorkflow();
        AppointmentWorkflow.StorageDecision decision = workflow.decide(
                new AppointmentWorkflow.AppointmentDocument("clinic-aurora", "appt-42", "intake.pdf", new byte[0]));
        check("tenant-clinic-aurora".equals(decision.bucket()), "tenant bucket");
        check("appointments/appt-42/intake.pdf".equals(decision.objectKey()), "appointment object key");
        check("appointment document ready".equals(decision.notification()), "patient-safe notification");
        check(!decision.notification().contains("appt-42"), "notification excludes patient identifiers");
        System.out.println("TenantPolicyTest passed");
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
