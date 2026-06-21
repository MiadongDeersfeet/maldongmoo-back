# Architecture — maldongmu-api (Step 1)

## Overview

`maldongmu-api` is the Spring Boot backend for the 말동무 PWA. Step 1 establishes shared infrastructure, session-based security, Oracle connectivity, MyBatis preparation, and minimal health/auth APIs.

## Package structure

```text
com.maldongmu.api
├── MaldongmuApiApplication.java
├── global/          # Cross-cutting concerns
├── auth/            # Login, session, OAuth (future)
├── member/          # Member domain (future Mapper)
├── health/          # Health check API
└── docs/            # Project documentation (repo docs/, not Java package)
```

## `global` package

Shared code used by all domains:

- **config** — Security, CORS, future shared beans
- **response** — `ApiResponse` unified JSON envelope
- **exception** — `ErrorCode`, `BusinessException`, `GlobalExceptionHandler`
- **security** — Authentication/authorization failure handlers
- **session** — Session attribute key constants

## `auth` package

Authentication and session-facing APIs.

| Sub-package       | Role (current / future)                                      |
|-------------------|--------------------------------------------------------------|
| controller        | `/api/csrf`, `/api/me`, future logout                        |
| dto               | Auth request/response records                                |
| service           | Future: session lifecycle, login orchestration               |
| handler           | Future: OAuth2 success/failure handlers                      |
| infrastructure    | Future: Kakao API client, OAuth2 user mapping                |

## `member` package

Member domain. **Not implemented in Step 1.**

| Sub-package | Role (future)                          |
|-------------|----------------------------------------|
| controller  | Member profile APIs                    |
| service     | Member business logic                  |
| mapper      | `MemberMapper` (MyBatis interface)     |
| dto         | Member DTOs                            |
| domain      | Member value objects / enums           |

## `health` package

Server liveness only — `GET /api/health`.

## Layering principle

```text
Controller → Service → Mapper (MyBatis)
```

- Controllers handle HTTP, validation, and `ApiResponse` wrapping.
- Services contain business rules and transaction boundaries.
- Mappers execute SQL via MyBatis XML in `src/main/resources/mapper/`.

## MyBatis locations (future)

| Type              | Location                                      |
|-------------------|-----------------------------------------------|
| Mapper interface  | `com.maldongmu.api.<domain>.mapper`           |
| Mapper XML        | `src/main/resources/mapper/**/*.xml`          |
| Type aliases      | `com.maldongmu.api` (package scan)            |

`@MapperScan("com.maldongmu.api.member.mapper")` is registered on the main application class. Additional domains (room, chat, etc.) will add mappers under their own packages.

## Why not JPA?

- Existing DB spec is Oracle table–centric (`TB_*`) with explicit SQL expectations.
- MyBatis gives direct control over SQL and aligns with the documented schema.
- JPA/Hibernate adds mapping overhead not required for this MVP backend.

## Why MyBatis is included now

Dependencies and configuration are prepared so the next phases can add:

- `TB_MEMBER` lookup/insert
- `TB_ROOM`, `TB_ROOM_MEMBER`
- Recitation sections, check-in records, amens, chat

Without retrofitting build or configuration later.

## Future domain expansion

| Domain      | Planned package              |
|-------------|------------------------------|
| room        | `com.maldongmu.api.room`     |
| recitation  | `com.maldongmu.api.recitation` |
| checkin     | `com.maldongmu.api.checkin`  |
| chat        | `com.maldongmu.api.chat`     |

Each domain follows Controller → Service → Mapper with XML under `resources/mapper/<domain>/`.
