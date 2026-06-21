# Security Baseline — maldongmu-api (Step 1)

## Authentication model

| Principle                         | Policy                                      |
|-----------------------------------|---------------------------------------------|
| JWT                               | **Not used**                                |
| Bearer / Access / Refresh tokens  | **Not used**                                |
| Client login state storage        | **Server session cookie only** (no localStorage) |
| Kakao token DB table              | **Not created**                             |

## Why session + Spring Session JDBC

- React SPA on `http://localhost:5173` and API on `http://localhost:8080` share auth via **HttpOnly session cookie** + CORS credentials.
- Sessions persist in Oracle (`SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`) for horizontal scaling and server restart survival.
- Kakao OAuth completes on the server; only the application session is exposed to the browser.

## Session cookie — `MALDONGMU_SESSION`

| Attribute  | Value                                      |
|------------|--------------------------------------------|
| Name       | `MALDONGMU_SESSION`                        |
| HttpOnly   | `true` (JavaScript cannot read)            |
| Path       | `/`                                        |
| SameSite   | `Lax`                                      |
| Secure     | `SESSION_COOKIE_SECURE` env (false local, true prod) |

After Kakao login, member id will be stored in session under `SessionConstants.LOGIN_MEMBER_ID`.

## CSRF policy

Session-based auth requires CSRF protection (not globally disabled).

| Item            | Value                              |
|-----------------|------------------------------------|
| Repository      | `CookieCsrfTokenRepository.withHttpOnlyFalse()` |
| Cookie name     | `XSRF-TOKEN` (default)             |
| Request header  | `X-XSRF-TOKEN`                     |
| Bootstrap API   | `GET /api/csrf`                    |

Only `XSRF-TOKEN` is readable by JavaScript. `MALDONGMU_SESSION` remains HttpOnly.

Invalid/missing CSRF on mutating requests:

```json
HTTP 403
{ "code": "AUTH_CSRF_INVALID", "message": "보안 토큰이 유효하지 않습니다." }
```

## CORS policy

| Setting            | Value                                                |
|--------------------|------------------------------------------------------|
| Origins            | `CORS_ALLOWED_ORIGINS` (comma-separated, no `*`)     |
| Credentials        | `true`                                               |
| Methods            | GET, POST, PUT, PATCH, DELETE, OPTIONS               |
| Headers            | Content-Type, Authorization, X-XSRF-TOKEN, X-Requested-With |

## 401 / 403 responses

All security failures return unified `ApiResponse` JSON.

| Case                    | HTTP | Code                 |
|-------------------------|------|----------------------|
| Not authenticated       | 401  | `AUTH_UNAUTHORIZED`  |
| Authenticated, no access| 403  | `AUTH_FORBIDDEN`     |
| Invalid CSRF            | 403  | `AUTH_CSRF_INVALID`  |

## Kakao OAuth2

Kakao OAuth2 Client Registration is loaded in **local** and **prod** profiles only (not in `test`).

| Item | Policy |
|------|--------|
| `client-id` | `${KAKAO_REST_API_KEY}` (local/prod YAML) or direct value in local secret file |
| `client-secret` | `${KAKAO_CLIENT_SECRET}` (local/prod YAML) or direct value in local secret file |
| Keys in source/Git | **Never stored** — local secret file (gitignored) or env / run configuration |
| Local dev (recommended) | `application-local-secret.yml` — copy from `application-local-secret.example.yml` |
| Local secret file | **Not committed** — optional import via `application-local.yml` |
| Production | **Environment variables only** — no local secret file |
| Login start | `GET /oauth2/authorization/kakao` |
| Callback | `GET /login/oauth2/code/kakao` |
| Scope (C-1) | **Not configured** — uses Kakao console consent defaults |
| C-1 scope | Authorization redirect (302 to Kakao) only |
| C-2 scope | User mapping, member lookup/insert, session `LOGIN_MEMBER_ID`, redirect to `/api/me` |
| Login success redirect | `GET /api/me` (browser JSON verification) |
| OAuth failure response | JSON `ApiResponse` (`AUTH_OAUTH_LOGIN_FAILED` or `MEMBER_INACTIVE`) |

**C-1 completed:** Client registration + `oauth2Login()` entry (no Success/Failure Handler, no `CustomOAuth2UserService`).

**C-2 completed:** Kakao user mapping, `TB_MEMBER` lookup/insert, session `LOGIN_MEMBER_ID`, OAuth success redirect to `GET /api/me`, extended `/api/me` response. Not included: React redirect, logout, profile sync, `hasJoinedRoom`.

**Next phase (after C-2 browser verification):**

Environment variables (prod and local fallback): `KAKAO_REST_API_KEY`, `KAKAO_CLIENT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

## Local development secrets (S-1)

For local profile only, optional `src/main/resources/application-local-secret.yml` holds DB and Kakao credentials.

| Item | Policy |
|------|--------|
| Example template | `application-local-secret.example.yml` (tracked in Git) |
| Actual secret file | `application-local-secret.yml` (**gitignored**) |
| Import | `optional:classpath:/application-local-secret.yml` in `application-local.yml` |
| Without secret file | Existing environment variable setup still works |
| Production | Does not use local secret file — env vars only |

Never commit real passwords or Kakao keys to Git or documentation.

## Client-side rules (React — future integration)

- Do **not** store Kakao tokens or login state in `localStorage`.
- Send cookies with `credentials: 'include'`.
- Read `XSRF-TOKEN` cookie and send `X-XSRF-TOKEN` header on POST/PUT/PATCH/DELETE.
