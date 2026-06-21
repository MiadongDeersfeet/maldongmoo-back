# Spring Session JDBC Setup

## Purpose

Spring Session JDBC stores HTTP sessions in Oracle so that:

- Login survives server restarts (when DB is available)
- Multiple API instances can share session state
- Session lifecycle is separate from business tables (`TB_*`)

## Required Oracle tables

Spring Session uses **dedicated** tables (not `TB_MEMBER` or other business tables):

| Table                      | Role                          |
|----------------------------|-------------------------------|
| `SPRING_SESSION`           | Session metadata, expiry      |
| `SPRING_SESSION_ATTRIBUTES`| Serialized session attributes |

DDL source: `docs/sql/SPRING_SESSION_ORACLE.sql`  
(from `spring-session-jdbc:3.5.7`, file `schema-oracle.sql`)

## Why auto DDL is disabled

```yaml
spring.session.store-type: jdbc
spring.session.jdbc.initialize-schema: never
```

- Production Oracle schemas are managed manually.
- Accidental DDL in shared DB environments is risky.
- DBA review is required before applying session tables.

## Before applying SQL

1. Confirm target schema/user and tablespace quotas.
2. Verify table names do not conflict with existing objects.
3. Review indexes (`SPRING_SESSION_IX1`–`IX3`) for naming standards.
4. Apply `docs/sql/SPRING_SESSION_ORACLE.sql` in a maintenance window.
5. Grant DML on session tables to the application DB user.

## Production checklist

- [ ] SQL applied and verified (`USER_TABLES`)
- [ ] App user has INSERT/UPDATE/DELETE/SELECT on both tables
- [ ] `SESSION_COOKIE_SECURE=true` on HTTPS
- [ ] CORS origins restricted to known front-end domains
- [ ] Session cleanup job / expiry monitoring (optional, Spring Session handles expiry queries)

## Session timeout — future configuration

Session max inactive interval is **not hardcoded** in Step 1.

When policy is decided, configure one of:

```yaml
# Option A — servlet session timeout
server.servlet.session.timeout: 30m

# Option B — Spring Session default max inactive (if using @EnableJdbcHttpSession maxInactiveIntervalInSeconds)
spring.session.timeout: 30m
```

Document the chosen value in deployment runbooks when finalized.

## Session vs business tables

| Layer            | Tables                         | Content                    |
|------------------|--------------------------------|----------------------------|
| Spring Session   | `SPRING_SESSION*`              | Auth session, CSRF-unrelated server state |
| Business         | `TB_MEMBER`, `TB_ROOM`, …      | Application domain data    |

Never store Kakao access tokens in session tables long-term; only application session keys (e.g. `LOGIN_MEMBER_ID`) after OAuth phase.

## Application configuration summary

```yaml
spring.session.store-type: jdbc
spring.session.jdbc.initialize-schema: never

server.servlet.session.cookie:
  name: MALDONGMU_SESSION
  http-only: true
  same-site: lax
  secure: ${SESSION_COOKIE_SECURE}
```

DataSource for Spring Session and MyBatis is the **same** Oracle `DataSource`.

## Local development configuration

Local profile (`application-local.yml`) supports optional secrets via:

```text
src/main/resources/application-local-secret.yml   # gitignored — create locally
src/main/resources/application-local-secret.example.yml   # template in Git
```

Setup:

```cmd
copy src\main\resources\application-local-secret.example.yml src\main\resources\application-local-secret.yml
```

Edit the secret file with your local DB username/password and Kakao keys. Do not commit it.

If the secret file is absent, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `KAKAO_REST_API_KEY`, and `KAKAO_CLIENT_SECRET` as environment variables instead.

Production continues to use environment variables only.
