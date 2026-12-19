# ShopStack backend setup

The service reads `DATABASE_PASSWORD` and `JWT_SECRET` from the environment. `JWT_SECRET` must contain at least 32 UTF-8 bytes. Set these values in your local shell or deployment secret manager; do not commit them or share them in logs. Flyway applies additive migrations on startup. Keep the existing PostgreSQL database and records in place.

## First administrator

Administrator provisioning is opt-in and has no built-in credentials. For a one-time local bootstrap, set `SHOPSTACK_BOOTSTRAP_ADMIN_ENABLED=true`, `SHOPSTACK_BOOTSTRAP_ADMIN_EMAIL`, and `SHOPSTACK_BOOTSTRAP_ADMIN_PASSWORD` (12–72 UTF-8 bytes), then start the backend. An optional `SHOPSTACK_BOOTSTRAP_ADMIN_FULL_NAME` can set the display name. The bootstrap creates an administrator only when no administrator exists; it fails safely if the chosen email belongs to a non-admin account. After the backend starts successfully, stop it, clear the bootstrap variables from the shell, and start it normally. The service never logs bootstrap credentials.

## Start

From this directory, with the required environment variables configured:

```powershell
..\apache-maven-3.9.11\bin\mvn.cmd spring-boot:run
```

Seller applications are submitted through `POST /api/auth/register/vendor` and remain pending until an administrator reviews them at `PATCH /api/admin/vendors/{profileId}/review` with `{"status":"APPROVED"}` or `{"status":"REJECTED"}`. Approved sellers must sign in again to receive the seller-authorized JWT.

## Vendor dashboard

The authenticated vendor workspace reuses `/api/vendor/dashboard`, `/products`, `/orders`, `/order-items/{id}/status`, and `/profile`. Date-filtered performance data is available from `GET /api/vendor/analytics?period=day|week|month&from=YYYY-MM-DD&to=YYYY-MM-DD`; `from` and `to` are optional. Dashboard alerts are derived from that vendor's persisted order items and inventory through `GET /api/vendor/notifications`.

Vendor images are uploaded through `POST /api/vendor/product-images` as multipart field `file` (JPEG, PNG or GIF, maximum 5 MB) and served from `/uploads/products/**`. Files are written under `SHOPSTACK_UPLOAD_DIR` (default `uploads`, relative to the backend working directory). Configure this to a persistent writable volume for deployments using ephemeral application instances or disks. Flyway V11 adds product active status and store description/logo columns; V12 adds fulfillment activity timestamps and backfills existing order items from their order date. Both migrations preserve existing rows.
