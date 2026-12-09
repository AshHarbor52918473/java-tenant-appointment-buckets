package com.example.healthtech;

public final class AppointmentWorkflow {
    public record AppointmentDocument(String tenantId, String appointmentId, String fileName, byte[] content) {}
    public record StorageDecision(String bucket, String objectKey, String notification) {}

    public StorageDecision decide(AppointmentDocument document) {
        String bucket = "tenant-" + clean(document.tenantId());
        String objectKey = "appointments/" + clean(document.appointmentId()) + "/" + clean(document.fileName());
        return new StorageDecision(bucket, objectKey, "appointment document ready");
    }

    public void store(AppointmentDocument document, InfraiClient client) {
        StorageDecision decision = decide(document);
        client.storageBucketCreate(decision.bucket());
        client.storageObjectPut(decision.bucket(), decision.objectKey(), InfraiClient.encode(document.content()),
                "appointment-" + document.appointmentId());
        client.storageObjectList(decision.bucket());
        client.storageObjectHead(decision.bucket(), decision.objectKey());
        System.out.println(decision.notification() + ": " + decision.objectKey());
    }

    private static String clean(String value) { return value.replaceAll("[^A-Za-z0-9_.-]", "-"); }
}
