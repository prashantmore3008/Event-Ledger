# Event Ledger API

A small Spring Boot application that accepts financial events, handles idempotency and out-of-order arrival, and computes account balances.

Prerequisites
- Java 17
- Maven 3.x

Run the application

```powershell
mvn spring-boot:run
```

Run tests

```powershell
mvn test
```

API endpoints
- POST /events  - submit an event (JSON body)
- GET /events/{eventId} - retrieve an event
- GET /events?account={accountId} - list events for account ordered by eventTimestamp
- GET /accounts/{accountId}/balance - get computed balance (credits - debits)

Example POST payload

```json
{
  "eventId": "evt-001",
  "accountId": "acct-123",
  "type": "CREDIT",
  "amount": 150.00,
  "currency": "USD",
  "eventTimestamp": "2026-05-15T14:02:11Z",
  "metadata": { "source": "mainframe-batch" }
}
```

Notes
- Uses H2 in-memory DB; no external DB required
- Idempotency enforced via unique constraint on `eventId`; duplicate submissions return the original event and do not alter balances
- Events are stored with their original `eventTimestamp`. Listing is ordered by timestamp and balance is computed by aggregating stored events (order-agnostic)


