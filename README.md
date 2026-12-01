# insurance_claimprocessing_fraud_triage_agent

It extracts data from claim forms, hospital bills and damage photos, then validates them against policy terms.
It flags inconsistencies such as duplicate bills or inflated amounts, then auto-approves simple claims or routes risky ones to an adjuster with a reasoned summary.

## Agents

| Agent | Package | What it does |
|---|---|---|
| Document Extraction (OCR) | `agent.extraction` | Reads the claim form, bills and photos with a vision model and returns structured claim data, plus warnings for anything illegible or inconsistent. |
| Policy Coverage (RAG) | `agent.coverage` | Retrieves the relevant clauses of the policy wording from pgvector and decides whether, and for how much, the claim is covered. |
| Fraud Scoring | `agent.fraud` | Runs deterministic rules (duplicate bills, inflated amounts, claimed amount above bill total), then a model review for inconsistencies rules cannot express. Score 0-100. |
| Adjudication | `agent.adjudication` | Auto-approves or routes to an adjuster, and writes the reasoned summary. |

Two rules hold throughout:

- **The auto-approve decision is plain code** (`AdjudicationPolicy`), not a model output. The model only writes the summary.
- **The system never rejects a claim by itself.** Anything that is not auto-approved goes to a human adjuster.

## Flowchart

```mermaid
flowchart TD
    A([Claimant submits claim form,<br/>hospital bills, damage photos]) --> B[REST API<br/>POST /api/claims]
    B --> C[(S3<br/>documents)]
    B --> D[(PostgreSQL<br/>claim record)]
    B --> E{{Kafka<br/>claim.submitted}}
    E --> F[Start Temporal workflow<br/>one per claim]

    subgraph WF [Temporal workflow: ClaimProcessingWorkflow]
        direction TB
        G[1. Document Extraction agent<br/>OCR via vision model]
        G --> H[2. Policy Coverage agent<br/>RAG over policy wording]
        G --> I[3. Fraud Scoring agent<br/>rules + model review]
        H --> J[4. Adjudication agent<br/>decision + reasoned summary]
        I --> J
        J --> K{Covered, no exclusions,<br/>low fraud score, under limit,<br/>no extraction warnings?}
        K -- Yes --> L[Auto-approve]
        K -- No --> M[Route to adjuster<br/>with summary]
        M --> N[Wait for adjuster signal<br/>escalate after 2 days]
        N --> O{Adjuster decision}
        O -- Approve --> P[Approved by adjuster]
        O -- Reject --> Q[Rejected by adjuster]
    end

    F --> G
    C -. documents .-> G
    V[(pgvector<br/>policy wording)] -. clauses .-> H
    T[(PostgreSQL<br/>bill history, tariffs)] -. lookups .-> I
    M --> R{{Kafka<br/>claim.review-required}}
    R --> S([Adjuster reviews<br/>POST /api/claims/id/review])
    S --> N
    L --> U{{Kafka<br/>claim.decided}}
    P --> U
    Q --> U
```

Coverage and fraud scoring run in parallel. Every agent call is a Temporal activity, so a failed model call, database write or Kafka publish is retried without redoing the steps that already succeeded, and a claim waiting on an adjuster survives restarts.

## Tech stack

| Concern | Technology |
|---|---|
| Language / framework | Java 21, Spring Boot 4.2, Spring AI 2.1 |
| Models | Anthropic chat model (vision + reasoning); local ONNX embeddings for RAG |
| Orchestration | Temporal Java SDK |
| Database | PostgreSQL (claims, bill history, tariffs) with pgvector (policy wording), Flyway migrations |
| Messaging | Kafka |
| Documents | S3 |
| Observability | Micrometer + OpenTelemetry (OTLP traces and metrics, including Temporal SDK metrics) |

## Package structure

```
src/main/java/com/insurance/claimtriage
├── ClaimTriageApplication.java
├── api/                      REST endpoints
│   ├── ClaimController           submit claim, get status, adjuster review
│   ├── PolicyController          upload policy wording for RAG
│   └── dto/
├── service/                  Claim intake and claim state
│   └── ClaimService              S3 upload -> DB -> publish claim.submitted
├── workflow/                 Temporal orchestration
│   ├── ClaimProcessingWorkflow(Impl)   the flow above; deterministic, no I/O
│   ├── ClaimActivities(Impl)           one activity per step; calls the agents
│   └── ClaimWorkflowGateway            start workflow / signal adjuster decision
├── agent/
│   ├── extraction/           DocumentExtractionAgent
│   ├── coverage/             PolicyCoverageAgent, PolicyIngestionService
│   ├── fraud/                FraudScoringAgent
│   │   └── rules/                FraudRule + DuplicateBillRule, InflatedAmountRule, AmountMismatchRule
│   └── adjudication/         AdjudicationAgent, AdjudicationPolicy
├── domain/                   JPA entities: Claim, ClaimDocument, BillRecord, ProcedureTariff
│   └── model/                    values passed between agents: ExtractedClaimData,
│                                 CoverageAssessment, FraudAssessment, AdjudicationResult, ...
├── persistence/              Spring Data repositories
├── messaging/                Kafka topics, ClaimEvent, publisher, claim.submitted listener
├── storage/                  DocumentStorage + S3 implementation
├── observability/            AgentObservations: a timer and a span per agent call
└── config/                   ClaimsProperties, Temporal, S3, Kafka topics

src/main/resources
├── application.yml
├── prompts/                  one system prompt per agent
└── db/migration/             Flyway schema
```

## Running locally

Requires JDK 21, Maven and Docker.

```bash
docker compose up -d                 # Postgres+pgvector, Kafka, Temporal, MinIO, OTel/Grafana

export ANTHROPIC_API_KEY=...
export S3_ENDPOINT=http://localhost:9000 S3_PATH_STYLE=true
export AWS_ACCESS_KEY_ID=minioadmin AWS_SECRET_ACCESS_KEY=minioadmin

mvn spring-boot:run
```

Temporal UI: http://localhost:8233 · Grafana: http://localhost:3000

```bash
# 1. Upload the policy wording once per policy
curl -F file=@policy.pdf http://localhost:8080/api/policies/POL-1001/wording

# 2. Submit a claim
curl -F policyNumber=POL-1001 -F claimType=HEALTH \
     -F claimForm=@claim-form.pdf -F bills=@bill-1.pdf -F bills=@bill-2.jpg \
     http://localhost:8080/api/claims

# 3. Check status, decision and summary
curl http://localhost:8080/api/claims/{claimId}

# 4. Adjuster verdict on a routed claim
curl -H 'Content-Type: application/json' \
     -d '{"approved":true,"approvedAmount":18500,"adjusterId":"adj-7","notes":"Bills verified with hospital"}' \
     http://localhost:8080/api/claims/{claimId}/review
```

## Configuration

Decision thresholds live under `claims.*` in `application.yml`:

| Property | Default | Meaning |
|---|---|---|
| `claims.adjudication.auto-approve-max-amount` | 50000 | Claims above this always go to an adjuster |
| `claims.adjudication.fraud-threshold` | 30 | Fraud score at or above this goes to an adjuster |
| `claims.fraud.tariff-tolerance` | 1.25 | A line item is inflated above reference price x this |
| `claims.fraud.mismatch-tolerance` | 0.05 | Allowed gap between claimed amount and bill total |

Inflated-amount detection compares bill line items to the `procedure_tariff` table, which starts empty; load your reference prices there.
