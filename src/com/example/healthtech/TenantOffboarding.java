package com.example.healthtech;

public final class TenantOffboarding {
    public void run(String tenantId, InfraiClient client) {
        String temporaryKeyEnvelope = client.accountKeysCreate("offboarding-" + tenantId, "offboard-" + tenantId);
        System.out.println("Store the clear-text key from this one-time creation response: " + temporaryKeyEnvelope);
        String bucket = "tenant-" + tenantId.replaceAll("[^A-Za-z0-9_-]", "-");
        client.storageBucketDelete(bucket);
        String temporaryId = extractId(temporaryKeyEnvelope);
        client.accountKeysRevoke(temporaryId);
    }

    private static String extractId(String envelope) {
        int marker = envelope.indexOf("\"id\":\"");
        if (marker < 0) throw new InfraiException("key id missing from create response");
        int start = marker + 7;
        int end = envelope.indexOf('"', start);
        return envelope.substring(start, end);
    }
}
