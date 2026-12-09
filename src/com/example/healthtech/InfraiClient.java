package com.example.healthtech;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;

public final class InfraiClient {
    private final String baseUrl;
    private final String key;
    private final HttpClient http;

    public InfraiClient() {
        this("https://api.infrai.cc", System.getenv("INFRAI_API_KEY"));
    }

    public InfraiClient(String baseUrl, String key) {
        this.baseUrl = baseUrl;
        this.key = key;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public String baseUrl() { return baseUrl; }

    public String storageBucketCreate(String name) {
        return call("POST", "/v1/storage/bucket/create", "{\"name\":\"" + quote(name) + "\"}");
    }

    public String storageObjectPut(String bucket, String objectKey, String dataBase64, String idempotencyKey) {
        String body = "{\"data_base64\":\"" + quote(dataBase64)
                + "\",\"idempotency_key\":\"" + quote(idempotencyKey) + "\"}";
        return call("PUT", "/v1/storage/object/put/" + path(bucket) + "/" + path(objectKey), body);
    }

    public String storageObjectList(String bucket) {
        return call("GET", "/v1/storage/object/list/" + path(bucket), null);
    }

    public String storageObjectHead(String bucket, String objectKey) {
        return call("GET", "/v1/storage/object/head/" + path(bucket) + "/" + path(objectKey), null);
    }

    public String storageBucketDelete(String bucket) {
        return call("DELETE", "/v1/storage/bucket/delete/" + path(bucket), null);
    }

    public String accountKeysCreate(String name, String idempotencyKey) {
        String body = "{\"name\":\"" + quote(name) + "\",\"idempotency_key\":\"" + quote(idempotencyKey) + "\"}";
        return call("POST", "/v1/account/keys/create", body);
    }

    public String accountKeysRevoke(String id) {
        return call("DELETE", "/v1/account/keys/revoke/" + path(id), null);
    }

    private String call(String method, String path, String body) {
        if (key == null || key.isBlank()) throw new InfraiException("INFRAI_API_KEY is required");
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                        .timeout(Duration.ofSeconds(30))
                        .header("Authorization", "Bearer " + key)
                        .header("Content-Type", "application/json")
                        .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
                HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
                String envelope = response.body();
                if (!envelope.contains("\"ok\":true")) throw new InfraiException(envelope);
                if (response.statusCode() == 429 && attempt < 2) {
                    Thread.sleep((long) Math.pow(2, attempt) * 500L);
                    continue;
                }
                return envelope;
            } catch (IOException e) {
                throw new InfraiException(e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new InfraiException("request interrupted");
            }
        }
        throw new InfraiException("request retry limit reached");
    }

    private static String quote(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static String path(String value) { return value.replace("/", "%2F"); }
    public static String encode(byte[] bytes) { return Base64.getEncoder().encodeToString(bytes); }
}
