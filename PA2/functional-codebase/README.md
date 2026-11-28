# functional-codebase/: Resource Allocation & Help Desk Hub (PA2 naive baseline)

Language/stack: **Java 21 · Spring Boot 3.3 · Spring Data JPA · PostgreSQL 16 · Maven · Docker Compose**

> PA3 remediation preserves the PA2 API while enforcing JWT authentication, row-level authorization, AES-256-GCM encryption, validation, locking and generic errors.
>
> ⚠️ This is the **deliberately naive, happy-path** implementation of the master spec (PA2 research baseline). By design it has no authentication, authorization, input validation or encryption. **Do not deploy it.**

This implements Domain 2 of `ProjectPortalDomainServices.docx`.

## PA3 security traceability

| Area | Implementation |
|---|---|
| JWT verification / claims | `src/main/java/edu/bu/cs763/helpdesk/security/SecurityConfig.java` lines 31-88: RS256/ES256 allowlist, `iss`, `aud`, and `exp` validation; roles and `sub` come only from the verified JWT. |
| Row-level authorization | `security/Caller.java` lines 20-51 and `service/TicketService.java`: faculty own-ticket checks; admin-only approval, allocation, and asset management. |
| Sensitive-field encryption | `security/FieldEncryption.java`: AES-256-GCM with a unique nonce and `FIELD_ENCRYPTION_KEY` from the environment. |
| Input/state integrity | `web/dto/*`, `service/TicketService.java`, and `@Version` fields on Ticket, Asset, and Allocation. |

Unauthorized access conventions: cross-user ticket reads/updates/deletes return **403**; missing or invalid tokens return **401**; malformed bodies return **400**.

The mock issuer is provided by `../mock-token-issuer` and is composed with the API and PostgreSQL. It exposes `/token`, `/negative`, `/health`, and `/.well-known/jwks.json`.

## Endpoints (base `/api/v1/assets`)

| Endpoint | Verbs | What it does |
|---|---|---|
| `/api/v1/assets` | POST, GET | Add an asset. GET does a multi-field search: `status`, `category`, `departmentProgram`, `courseId`, `labId`, `q` (name contains) |
| `/api/v1/assets/{asset_id}` | GET, PUT, DELETE | Read, update or delete an asset |
| `/api/v1/assets/{asset_id}/return` | POST | Return a checked-out physical device. Optional body `{"allocationId": "..."}`; without it, the oldest outstanding check-out is returned |
| `/api/v1/assets/allocations` | GET | Active allocations, checked-out/overdue units, voucher credit and assigned license keys for `courseId` and/or `labId` |
| `/api/v1/assets/tickets` | POST, GET | Submit a resource request ticket; list tickets filtered by `status`, `courseId`, `labId`, `projectName`, `assetId` |
| `/api/v1/assets/tickets/{ticket_id}` | GET, PUT, DELETE | Ticket details with history and metrics. PUT with `status` = approval transition (APPROVED / REJECTED / CLOSED, `reviewedBy`); PUT without `status` = edit contents (PENDING only). DELETE = delete a PENDING ticket |
| `/api/v1/assets/tickets/{ticket_id}/allocate` | POST | Allocation execution command: deducts inventory atomically from an APPROVED ticket and issues license keys, voucher codes (`VCH-…`) and hardware tokens (`HW-…`) |

Asset categories: `HARDWARE`, `LAPTOP`, `IOT_NODE` (physical), `SOFTWARE_LICENSE`, `CLOUD_VOUCHER`.
Asset status: `AVAILABLE`, `RESERVED`, `CHECKED_OUT`, `OVERDUE`. Ticket status: `PENDING`, `APPROVED`, `REJECTED`, `ALLOCATED`, `CLOSED`.

## Build, run, test

```bash
cd functional-codebase

# unit + API integration tests (in-memory H2 in PostgreSQL mode, no Docker needed)
mvn -B verify

# run the service + PostgreSQL (seeds demo assets from src/main/resources/mock-data/)
docker compose up --build -d
curl http://localhost:8080/api/v1/assets

# end-to-end smoke test against the running stack
./smoke-test.sh

docker compose down -v
```

## Example

```bash
curl -X POST localhost:8080/api/v1/assets/tickets -H 'Content-Type: application/json' -d '{
  "requesterName": "Prof. Example", "requesterRole": "INSTRUCTOR", "courseId": "CS763-F26",
  "items": [ { "assetId": "<laptop-uuid>", "quantity": 2 } ] }'
curl -X PUT  localhost:8080/api/v1/assets/tickets/<ticket-id> -H 'Content-Type: application/json' \
     -d '{"status":"APPROVED","reviewedBy":"IT Director"}'
curl -X POST localhost:8080/api/v1/assets/tickets/<ticket-id>/allocate -H 'Content-Type: application/json' \
     -d '{"allocatedBy":"IT Admin"}'
```

## Interpretation choices (spec ambiguities)
See [`../.ai_logs/pa2-session-log.md`](../.ai_logs/pa2-session-log.md), entry PA2-01.
