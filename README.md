# maldongmoo-back

Spring Boot API for 말동무 (maldongmoo).

## Upload limits (all environments)

Voice upload limits are defined in `src/main/resources/application.yml` (included in the built JAR):

| Setting | Value | Role |
|---------|-------|------|
| `app.upload.max-voice-file-size` | 25MB | Service policy: max voice file size |
| `spring.servlet.multipart.max-file-size` | 30MB | Servlet multipart limit (header/boundary margin) |
| `spring.servlet.multipart.max-request-size` | 30MB | Same for full request body |

Production does not require a separate `application-prod.yml`. Override any key via environment variables or your deployment platform, for example:

- `APP_UPLOAD_MAX_VOICE_FILE_SIZE=25MB`
- `SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE=30MB`
- `SPRING_SERVLET_MULTIPART_MAX_REQUEST_SIZE=30MB`

### Reverse proxy (nginx)

If nginx sits in front of the API, set `client_max_body_size` to **30M or higher** on the upstream location; otherwise large voice uploads may be rejected before they reach Spring Boot.

## Web Push (v0)

Spec: [`../docs/PUSH_NOTIFICATION_SPEC.md`](../docs/PUSH_NOTIFICATION_SPEC.md)

### Database

Run once per environment:

```sql
-- docs/sql/TB_PUSH_SUBSCRIPTION_ORACLE.sql
```

### VAPID keys

Generate keys (Node.js):

```bash
npx web-push generate-vapid-keys
```

Set environment variables (see `.env.example`):

| Variable | Description |
|----------|-------------|
| `VAPID_PUBLIC_KEY` | Browser subscription + SW |
| `VAPID_PRIVATE_KEY` | Server-only; never expose |
| `VAPID_SUBJECT` | e.g. `mailto:dev@maldongmoo.local` |
| `PUSH_ENABLED` | `true` (default) |

Without keys, push APIs respond but **no notifications are sent** (`app.push.isReady()` is false).

### Local test flow

1. Apply DDL, set VAPID env vars, restart API.
2. Start front (`npm run dev`) — service worker uses `injectManifest` (`src/sw.js`).
3. Log in, allow browser notification permission.
4. Trigger events in another account/browser: chat, first check-in, amen, encourage.

Foreground suppression: if the target tab is open on the matching room/tab, the SW skips showing the notification.
