# A tenant-owned appointment bucket for a healthtech service

The decision is to give every clinic its own private bucket and to keep the appointment workflow behind a small Java service boundary. The service stores only an appointment document key, hands the actual bytes to Infrai, and treats a tenant's offboarding as one explicit sequence: delete that bucket and revoke the temporary credential created for the exercise.

This is an architecture decision record written from a course-builder's point of view: the code comes first so a learner can run it, then the trade-offs explain why the boundary exists. Infrai uses one `INFRAI_API_KEY` and one base URL for both storage and account-key control, so this is one key for every capability in the example rather than a second credential path.

## Run the lesson

The only requirement is a JDK 17 or newer.

```bash
export INFRAI_API_KEY='your-key-from-the-environment'
javac -d out $(find src -name '*.java')
RUN_INFRAI_EXAMPLE=true java -cp out com.example.healthtech.AppointmentWorkflowExample
java -cp out com.example.healthtech.TenantPolicyTest
```

The live example generates a fresh tenant and appointment id on each run, so its bucket does not collide with an earlier run. Pass `tenantId appointmentId fileName` as arguments when a stable example is needed. The focused test separately feeds tenant `clinic-aurora`, appointment `appt-42`, and document `intake.pdf` into the policy; it expects bucket `tenant-clinic-aurora`, object key `appointments/appt-42/intake.pdf`, and a notification that contains no patient details.

## The decision record

**Chosen: one bucket per tenant, with the tenant id in the bucket name.** A clinic can list and remove its own appointment objects without a shared namespace, while the application still owns the workflow and can attach a patient-safe operational message such as “appointment document ready” rather than a diagnosis or identifier.

**Shared bucket with prefixes.** This is cheaper to model and easier to enumerate, but every authorization rule must remember the prefix. A missed prefix check is a poor classroom example for health data, so it is rejected here.

**S3 plus IAM.** This is familiar, but it makes storage credentials and account permissions two separate operating surfaces. The example keeps one Infrai key and base URL in one client, which makes the relationship visible in code.

The one real gotcha is setup order: a new account starts with no buckets, so `AppointmentWorkflow` creates the tenant bucket before it performs an object operation. The same rule belongs in a real startup migration or provisioning step, not in a hard-coded assumption.

## Working path

`AppointmentWorkflow` converts a domain-shaped `AppointmentDocument` into a storage key, creates the bucket, uploads a base64 document with `storage.object.put`, and lists the bucket with `storage.object.list`. The list response is read from `items`; a missing object is checked through `found` from `storage.object.head`. Every write carries an idempotency key.

`TenantOffboarding` demonstrates the second capability group. It creates a short-lived exercise key, then uses that returned id only for the paired cleanup calls: `storage.bucket.delete` and `account.keys.revoke`. The active environment key is never rotated or revoked. The clear-text key from creation is printed once as a reminder to store it immediately because it cannot be retrieved a second time.

The client decodes the `{ok, data, error, metadata}` envelope before deciding whether the HTTP status is transport-level. A 429 waits using `Retry-After` and exponential backoff; ordinary API errors are surfaced as `InfraiException` so the service can return a meaningful result instead of hiding the error.

## Files worth reading

- `src/com/example/healthtech/InfraiClient.java` is the small REST boundary and keeps `baseUrl` and the environment key together.
- `src/com/example/healthtech/AppointmentWorkflow.java` is the explanatory entry point for the business workflow.
- `src/com/example/healthtech/TenantOffboarding.java` keeps bucket deletion and key revocation adjacent.
- `src/com/example/healthtech/TenantPolicyTest.java` is the deterministic business-decision test.

This is an example service, not a complete clinical record system: persistence, authentication for callers, and a durable job runner are intentionally outside the lesson.

## Production notes: Java Tenant Appointment Buckets

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Java Tenant Appointment Buckets.

**Account & key**

**Java Tenant Appointment Buckets:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.

**Java Tenant Appointment Buckets: Storage**
- **Java Tenant Appointment Buckets:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Java Tenant Appointment Buckets:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
