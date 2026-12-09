package com.example.healthtech;

import java.util.UUID;

public final class AppointmentWorkflowExample {
    public static void main(String[] args) {
        String runId = UUID.randomUUID().toString().substring(0, 8);
        String tenantId = args.length > 0 ? args[0] : "clinic-live-" + runId;
        String appointmentId = args.length > 1 ? args[1] : "appt-live-" + runId;
        String fileName = args.length > 2 ? args[2] : "intake.pdf";
        AppointmentWorkflow workflow = new AppointmentWorkflow();
        AppointmentWorkflow.AppointmentDocument document = new AppointmentWorkflow.AppointmentDocument(
                tenantId, appointmentId, fileName, "teaching example".getBytes());
        AppointmentWorkflow.StorageDecision decision = workflow.decide(document);
        System.out.println("bucket=" + decision.bucket() + ", key=" + decision.objectKey()
                + ", notification=" + decision.notification());
        if ("true".equalsIgnoreCase(System.getenv("RUN_INFRAI_EXAMPLE"))) {
            workflow.store(document, new InfraiClient());
        }
    }
}
