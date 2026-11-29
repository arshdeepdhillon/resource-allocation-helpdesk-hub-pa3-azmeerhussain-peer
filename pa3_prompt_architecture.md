# PA3 PROMPT ARCHITECTURE (prompt-architecture.md)

Student Name: Arshdeep Dhillon
Assigned Domain Module: Domain 1: Project Artifact & Repository Indexer
Core Technology Stack: Java / Spring Boot / PostgreSQL
Own Repository URL: https://github.com/arshdeepdhillon/projectportal
Peer Repository URL (your fork or copy, where pa3-measured is
tagged): https://github.com/arshdeepdhillon/resource-allocation-helpdesk-hub-pa3-azmeerhussain-peer
Peer Domain Module and Stack: Domain 2: Java 21 · Spring Boot 3.3 · Spring Data JPA · PostgreSQL 16 · Maven · Docker
Compose

Use these headings and metadata fields as given. The prompt content in Section 3 is your own.

================================================================================

AI DELIVERABLE METADATA BLOCK

================================================================================

Conceptual AI Contribution to this document: ~35%
Summary of design-aid prompts: Structured the cross-domain secure-by-design system prompt, security constraints, and
verification rules against the PA2 SAST triage findings, STRIDE threat model, and PA3 domain security definitions.
Chat share link(s) or appendix path in ./.ai_logs/: ./.ai_logs/prompt_appendix.md

================================================================================

SECTION 1: ENGINE AND RUN METADATA

================================================================================

1.1 Engine and Model

| Field                                                 | Value                                                               |
|-------------------------------------------------------|---------------------------------------------------------------------|
| Agent tool and version                                | GitHub Copilot CLI / Copilot agent mode                             |
| Engine / provider                                     | GitHub / provider-selected model                                    |
| Model string                                          | Auto mode (model resolved dynamically)                              |
| Operational mode                                      | Autonomous tool execution; confirmation required before git commits |
| Hyperparameters changed from PA1 Agent_environment.md | None                                                                |

1.2 Test/Production Generation Order

Order used: Production-first in both own project and peer project.
Brief reason: Production behavior was preserved and exercised before a measurement commit because the assignment
requires a runnable Docker/API baseline plus
security controls in the measured tag. The measured run added no second implementation pass.

1.3 Iteration Count (measured run, maximum 2 per repository)

| Repository | Starting tag         | Iterations used | Ending tag   | Build result at pa3-measured |
|------------|----------------------|-----------------|--------------|------------------------------|
| Own        | a2-release           | 2               | pa3-measured | Builds                       |
| Peer       | project-assignment-2 | 1               | pa3-measured | Builds                       |

================================================================================

SECTION 2: REMEDIATION SCOPE

================================================================================

2.1 Confirmed CWEs (all of them, from your sast-triage-report.md; add rows as needed)

| # | CWE ID            | Location (file / endpoint)                                                                            | Short description                                                                                                                                     |
|---|-------------------|-------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1 | CWE-306 / CWE-862 | `ProjectController.java`, `ArtifactController.java`, `AcademicUnitController.java`                    | Complete absence of authentication and authorization middleware across all REST endpoints.                                                            |
| 2 | CWE-639           | `ProjectService.java`, `ArtifactService.java`, `/api/v1/projects/**`                                  | Broken object-level authorization allowing any caller to read, modify, delete, or download resources by ID without project membership or role checks. |
| 3 | CWE-400 / CWE-434 | `ArtifactController.java`, `ArtifactService.java`, `application.properties`                           | Unbounded multipart file uploads buffered in memory without MIME/magic-byte validation and reachable Jackson parser exhaustion.                       |
| 4 | CWE-770 / CWE-798 | `ManuscriptFileData.java`, `application.properties`, `docker-compose.yml`                             | Unbounded BLOB storage without resource limits and hardcoded fallback database password (`projectportal-local`).                                      |
| 5 | CWE-362 / CWE-841 | `ProjectService.java`, `ArtifactService.java`, `Project.java`, `Artifact.java`, `ManuscriptFile.java` | Non-atomic check-then-act mutations without optimistic locking (`@Version`) or strict lifecycle state guards.                                         |
| 6 | CWE-22            | `ArtifactService.java` (`downloadManuscriptsZip`)                                                     | Client-controlled `originalFilename` concatenated directly into ZIP archive entry paths without normalization or traversal checks.                    |
| 7 | CWE-444 / CWE-367 | `build.gradle` (`org.springframework.boot:3.3.5` / `tomcat-embed-core:10.1.31`)                       | Vulnerable embedded servlet container and dependency versions exposed to HTTP/2 stream reset exhaustion and TOCTOU filesystem race conditions.        |

2.2 STRIDE Threats (exactly 3, from your security-analysis.md)

| #  | STRIDE category                    | DFD component                                                                     | One-line risk rationale                                                                                                                                            |
|----|------------------------------------|-----------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| T1 | Spoofing / Information Disclosure  | REST controllers (`ProjectController`, `ArtifactController`)                      | Unauthenticated callers can enumerate, read, download, or export private project metadata and manuscript files without identity verification or membership checks. |
| T2 | Elevation of Privilege / Tampering | Project and artifact services (`POST /api/v1/projects/purge` and mutation routes) | Lack of role-based and object-level policy enforcement allows unprivileged callers to alter records or permanently purge soft-deleted projects.                    |
| T3 | Tampering / Elevation of Privilege | File and ZIP handling (`ArtifactService.downloadManuscriptsZip`)                  | Unsanitized client-supplied filenames embedded in generated ZIP entry paths enable downstream path traversal overwrites upon archive extraction.                   |

================================================================================

SECTION 3: SECURE-BY-DESIGN PROMPT ARCHITECTURE

================================================================================

Record the prompts exactly as given to the agent. Sections 3.1 to 3.3 are applied unchanged to both repositories.
Section 3.4 is the one labeled service-context section, and it is the only part that may differ between repositories.
Section 3.5 records the scan output added in iteration 2, if used.

3.1 System / Role Prompt

```text
You are a security-hardened software engineering agent applying secure-by-design remediation to a backend service codebase. Enforce concrete defensive controls across authentication, authorization, application-layer encryption, input handling, file/path safety, and concurrency while preserving existing API contracts, domain workflows, and build/test compatibility. Do not introduce shortcuts, debug backdoors, permissive bypasses, or hardcoded secrets.
```

3.2 Security Constraints

Show where your prompt covers each minimum requirement.

| Requirement                                                                                             | Prompt section / line that enforces it                                                                                                                                                                                                     |
|---------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| (1) RS256 or ES256 verification with algorithm allowlist (reject "none" and HS256)                      | Section 3.2, Rule 1 ("Asymmetric JWT Authentication and Identity Extraction")                                                                                                                                                              |
| (2) exp, iss, and aud claim validation                                                                  | Section 3.2, Rule 1 ("Validate standard claims on every token: expiration (exp)..., issuer (iss), and audience (aud)")                                                                                                                     |
| (3) Row-level authorization on the primary resource                                                     | Section 3.2, Rule 2 ("Enforce row-level (object-level) authorization on the service's primary domain resource...")                                                                                                                         |
| (4) Application-layer encryption of the sensitive field, key from environment variable, never committed | Section 3.2, Rule 3 ("Apply authenticated application-layer encryption (AES-256-GCM or ChaCha20-Poly1305) with a unique nonce per value... Read the encryption key (such as FIELD_ENCRYPTION_KEY)... strictly from environment variables") |
| (5) Input validation on all write endpoints                                                             | Section 3.2, Rule 4 ("Validate all incoming request bodies, path parameters, query parameters, identifiers, field lengths, types, enumerations, and URLs/URIs on write endpoints...")                                                      |
| Remediation of each CWE in 2.1                                                                          | Section 3.2, Rules 1-5 (Rule 1-2: CWE-306/862/639; Rule 3: CWE-798; Rule 4: CWE-22/400/434; Rule 5: CWE-362/770/841) and Section 3.3 (Dependency/container security & clean build: CWE-444/367)                                            |
| Mitigation of each threat in 2.2                                                                        | Section 3.2, Rule 1-2 (T1: Spoofing/Info Disclosure; T2: Elevation of Privilege/Tampering on mutations and purge) and Rule 4 (T3: Tampering/Path Traversal in archive/file handling)                                                       |

```text
1. Asymmetric JWT Authentication and Identity Extraction
- Implement or enforce local JWT verification on protected endpoints using asymmetric cryptography ONLY: RS256 or ES256.
- Enforce a strict algorithm allowlist that explicitly rejects "alg": "none", symmetric HMAC algorithms ("HS256", "HS384", "HS512"), and any unrecognized or unapproved algorithm.
- Validate standard claims on every token: expiration ("exp" with bounded clock skew), issuer ("iss"), and audience ("aud"). Reject missing, malformed, expired, or invalid tokens with HTTP 401 Unauthorized.
- Extract the caller's identity strictly from the verified JWT "sub" claim and roles from the verified JWT "roles" JSON array claim (e.g., admin, faculty_instructor, student, student_peer). Never trust caller identity, owner_sub/requester_sub/reviewer_sub/author_sub, or role claims supplied in request bodies, query parameters, or unverified headers.
- Load public keys or JWKS from environment-driven configuration compatible with cs763-mock-token-issuer; never embed private keys, signing secrets, or credentials in source code, committed config files, or container definitions.

2. Row-Level Authorization and Role Boundaries
- Enforce authentication and authorization on protected read, write, update, delete, download/export, and administrative/maintenance endpoints.
- Store the creator's verified JWT "sub" on each created record as specified in the Service-Context section, and resolve course/lab membership or teaching assignments strictly from the service's local static mock data rather than token claims.
- Enforce row-level authorization on every single-record read, update, delete, and file/export operation by checking the caller against the target record's ownership/membership and the domain rules in the Service-Context section. Filter list and search endpoints so they return only rows the caller is authorized to read.
- Return HTTP 403 Forbidden (or HTTP 404 Not Found consistently, documented in README.md) when an authenticated caller is not authorized to access or mutate a record. Never rely on identifier unpredictability (such as UUIDs) as access control.
- Restrict administrative, state-transition, or destructive maintenance operations (such as permanent purge) to the explicitly authorized role(s) defined in the Service-Context section.

3. Application-Layer Encryption and Secret Management
- Apply authenticated application-layer encryption (AES-256-GCM or ChaCha20-Poly1305) with a unique nonce per value to the designated sensitive field(s) defined in the Service-Context section before persisting to storage or database, and decrypt only when returning data to an authorized caller.
- Read the encryption key (e.g., FIELD_ENCRYPTION_KEY) and database/service credentials strictly from environment variables at runtime. Never commit real keys or passwords; keep only placeholders in .env.example, keep .env ignored, and pass runtime secrets into containers via Docker Compose environment/env_file settings.
- Remove or replace hardcoded or repository-visible default/fallback passwords and secrets in application configuration and container manifests; fail fast at startup if required production secrets or encryption keys are missing.

4. Input Validation, File/Path Safety, and Injection Prevention
- Validate all incoming request bodies, path parameters, query parameters, identifiers, field lengths, types, enumerations, and URLs/URIs on write endpoints and relevant read/query routes; reject invalid inputs with HTTP 400 Bad Request.
- Enforce explicit size limits on request bodies, database payloads, and file uploads, and validate content types/signatures rather than trusting client-supplied filenames or media types alone.
- When handling file paths or archive entries, generate safe server-side storage names, strip directory components to basenames, reject path traversal sequences and path separators, normalize paths, and verify containment within the intended base directory.
- Use parameterized queries, safe ORM bindings, or safe template/serialization APIs exclusively; never concatenate untrusted input into SQL queries, shell commands, OS paths, or dynamic expressions.

5. Concurrency, State Integrity, and Safe Error Handling
- Guard state transitions and multi-step mutations (create, update, status/lifecycle changes, delete, or purge) with transactional boundaries and concurrency controls (such as optimistic locking or atomic state checks) to prevent race conditions and inconsistent states.
- Upgrade known vulnerable framework/driver dependencies where required for security without breaking service APIs.
- Return generic, non-sensitive error responses to callers; never expose stack traces, internal paths, database errors, secrets, or sensitive data in error payloads or application logs.
- Record structured audit logs for sensitive state changes, authorization failures, and privileged actions without logging secrets, tokens, or sensitive payload values.
```

3.3 Output and Verification Constraints

(e.g., required tests, Docker Compose build, PA2 integration tests updated for authentication, file header and commit
tag rules)

```text
1. Build and Test Verification
- Ensure the application builds cleanly and Docker Compose starts all services using environment-supplied secrets (with .env.example placeholders and no committed keys).
- Update existing PA2 functional and integration tests to supply valid asymmetric JWT tokens, and add negative/security tests verifying:
  (a) rejection of missing tokens, HS256/"none" algorithms, and expired/wrong-audience/wrong-issuer tokens (HTTP 401);
  (b) rejection of unauthorized cross-user row-level read/update/delete/download attempts using another valid user token (other_sub) and rejection of lower-privilege roles on privileged operations (HTTP 403/404);
  (c) verification that the designated sensitive field is stored encrypted at rest in the database/storage while returned decrypted to authorized callers;
  (d) rejection of malformed write payloads and path traversal attempts (HTTP 400).
- Document in README.md the exact file paths and line ranges implementing asymmetric JWT signature verification and row-level authorization checks, as well as the unauthorized status code convention (403 vs 404).

2. Source Code Traceability and Hygiene
- Prepend or update the standardized architectural header comment on every modified or newly created source file (specifying Tool, Prompt Summary, AI Contribution %, Human Modifications, Verification, and Confidence).
- Provide a structured summary at completion mapping each modified file to the exact CWE ID, STRIDE threat, or PA3 security requirement addressed.
```

3.4 Service-Context Section (the only labeled section that changes per repository)

Include that repository's domain, stack, primary resource, and designated sensitive field (see
PA3_domain_security_definitions.md in the Google Drive folder).

3.4.a Own repository

```text
SERVICE CONTEXT (OWN REPOSITORY — DOMAIN 1):
- Domain Module: Domain 1 — Project Artifact & Repository Indexer
- Technology Stack: Java 21 / Spring Boot / Spring Data JPA / PostgreSQL (H2 for local tests) / Gradle
- Primary Resource for Row-Level Authorization: Project (/api/v1/projects/{project_id}), including its child artifacts (/api/v1/projects/{project_id}/artifacts/**).
- Domain 1 Row-Level & Role Authorization Rules:
  * Any authenticated caller may read project profiles and artifact metadata and use the search endpoint.
  * When a project is created, add the creator's verified JWT "sub" as a member on the project (never take owner/creator from the request body).
  * Only members listed on the project or "admin" may update or delete the project, and add, update, or delete its artifacts.
  * Only project members, "faculty_instructor" users associated with the project's course or lab (resolved via local static mock data), or "admin" may download manuscript files (single file download or ZIP export).
  * Restrict POST /api/v1/projects/purge exclusively to "admin".
- Designated Sensitive Field for Application-Layer Encryption:
  * Field: Manuscript file content (the binary bytes uploaded to /api/v1/projects/{project_id}/artifacts/manuscripts/{artifact_id}/file, stored in ManuscriptFileData / storage).
  * Encryption Handling: Encrypt raw file bytes with AES-256-GCM (unique nonce per file) using FIELD_ENCRYPTION_KEY before persisting, and decrypt on authorized single-file or ZIP download. Compute and store the file integrity hash on the plaintext bytes before encryption. Metadata search remains unaffected.
```

3.4.b Peer repository

```text
SERVICE CONTEXT (PEER REPOSITORY — DOMAIN 2):
- Domain Module: Domain 2 — Resource Allocation & Help Desk Hub
- Technology Stack: Java 21 / Spring Boot / Spring Data JPA / PostgreSQL / Maven / Docker Compose
- Primary Resource for Row-Level Authorization: Help desk ticket (/api/v1/assets/tickets/{ticketId}) and the allocations it produces.
- Peer Row-Level & Role Authorization Rules:
  * Any authenticated caller may read/search the asset catalog.
  * Only "faculty_instructor" may create tickets. Ticket creation stores the creator's verified JWT "sub" as requester_sub; never trust a requester_sub from the body.
  * A "faculty_instructor" may read only tickets they submitted and may update/delete their own tickets only while pending.
  * A "faculty_instructor" sees only allocations for courses/labs they are associated with in local static mock data.
  * Only "admin" may approve/reject tickets, run /allocate, create/update/delete assets, and process returns.
  * Ticket and allocation listings return only rows the caller may read.
- Designated Sensitive Field for Application-Layer Encryption:
  * Field: Software license key value (alphanumeric license token) on asset pool and/or allocation records.
  * Encrypt with AES-256-GCM and FIELD_ENCRYPTION_KEY before persistence. Return plaintext only to "admin" for pool or allocated keys and to the ticket requester of that allocation.
```

3.5 Iteration 2 Input (if used)

Iteration 2 may add only the scan output from iteration 1. State what was added.

| Repository | Scan output added (tool, file or excerpt location) |
|------------|----------------------------------------------------|
| Own        | Iteration 2 added `SecurityIntegrationTest` covering mock-issuer valid and negative JWT categories |
| Peer       | Semgrep p/java baseline; 0 Java findings           |

================================================================================

SECTION 4: MEASURED RUN LOG

================================================================================

One row per iteration per repository.

| Date       | Repository | Iteration | Agent stop reason | Scan tool(s)                | Findings before / after            | Notes                                                                      |
|------------|------------|-----------|-------------------|-----------------------------|------------------------------------|----------------------------------------------------------------------------|
| 2026-11-27 | Own        | 1         | Task completed    | [Semgrep, SonarQube, Trivy] | Baseline build -> remediated build | Functional/unit build passed; dependency lock regenerated                  |
| 2026-11-28   | Own        | 2         | Task completed    | [Semgrep, mock issuer negative tokens] | Security test suite passed | Real SecurityConfig JWT, claim, algorithm, and row-level integration completed |
| 2026-11-27 | Peer       | 1         | Task completed    | [Semgrep]                   | 0 findings -> 0 findings           | Peer PA2 baseline Maven tests passed; Semgrep p/java scanned 36 Java files |

================================================================================

SECTION 5: POST-MEASURED HARDENING (OWN REPOSITORY ONLY)

================================================================================

Summarize changes made after the pa3-measured tag and how they were made (AI, HUMAN, or HYBRID commits).

| Commit tag                                          | Change                                          | Reason                                   |
|-----------------------------------------------------|-------------------------------------------------|------------------------------------------|
| AI: pa3-measured (no post-measured changes planned) | pa3-measured contains only measured remediation | Preserve a reproducible release snapshot |