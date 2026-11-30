# Lost & Found Management System

People can browse lost and found reports, create and manage their own reports, update their profiles, and recover their accounts by email. Administrators can view platform totals and browse the user directory.

## Local setup

The frontend uses Node.js and Vite. The backend uses Java 17, the included Maven wrapper, MySQL, Redis, and SMTP.

Set the following variables in the environment that launches Spring Boot. Use a separate development database and mail inbox. Store credentials outside the repository.

| Variable | Purpose |
| --- | --- |
| `SERVER_PORT` | Set to `9000` for the local frontend default. |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | MySQL JDBC connection and account. |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Use `validate` with an existing schema. Use `update` only for a disposable local database. |
| `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PORT`, `SPRING_DATA_REDIS_PASSWORD` | Redis connection. Set the password if your instance requires one. |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | SMTP connection and credentials. Configure SMTP authentication and TLS according to your provider. |
| `APP_MAIL_FROM` | Optional verified sender for password-recovery email. Defaults to the configured SMTP username when available. |
| `APP_CORS_ALLOWED_ORIGIN` | Frontend origin, including scheme and optional port. Defaults to `http://localhost:5173`. |
| `VITE_API_BASE_URL` | API origin at frontend build time. Defaults to `http://localhost:9000`. |

From the repository root, start the frontend with `npm ci` followed by `npm run dev`. From the `lostfound` directory, start Spring Boot with `.\mvnw.cmd spring-boot:run` on Windows or `./mvnw spring-boot:run` on macOS and Linux.

## Deploy the backend to Render

Create a Docker Web Service connected to the GitHub repository. Set the branch to `main`, the root directory to `lostfound`, and the Dockerfile path to `./Dockerfile`. Leave the Docker command blank. The container listens on Render's `PORT`, which defaults to `10000`.

Set your hosted MySQL, Redis, and SMTP settings using the environment variables listed above. Set `APP_CORS_ALLOWED_ORIGIN` and `APP_PUBLIC_URL` to your deployed frontend origin. Build the frontend with `VITE_API_BASE_URL` set to the Render backend URL. Provision the MySQL schema and apply the claims migration before starting the backend with schema validation.

Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` as Render environment variables for admin bootstrapping. If the frontend and API run on different sites over HTTPS, set `SERVER_SERVLET_SESSION_COOKIE_SAME_SITE=none` and `SERVER_SERVLET_SESSION_COOKIE_SECURE=true` so the browser can send the session cookie on credentialed requests.

New Render uploads use the MySQL `uploaded_photos` table so they survive container replacement. The Docker configuration initializes this table. If you override SQL initialization or the application account cannot create tables, apply `lostfound/src/main/resources/db/uploaded-photos.sql` once with a database administrator account. Local runs continue to store photos on disk. Old URLs still require the original files. For legacy files mounted at `/app/uploads`, make the disk writable by UID and GID `10001`. Render's free web services block SMTP port `587`, which the Gmail configuration uses.

For OTP delivery on Render Free, set `APP_MAIL_BREVO_API_KEY` and `APP_MAIL_FROM` (a sender enabled in Brevo). Optionally set `APP_MAIL_FROM_NAME` for the display name. Keep the existing Spring mail settings for report notifications and local SMTP fallback. Set `SPRING_DATA_REDIS_URL` to the Upstash TLS connection URL beginning with `rediss://`. Add secrets directly in Render.

## Item requests and moderation

Run `lostfound/db/item-claims.sql` once on the application MySQL database before deploying with schema validation. The migration creates one table and keeps existing report tables intact.

Use **Request item** on a found report or **I found this item** on a lost report. Report owners open **View requests** to track requests received on their posts. Admins review requests from the dashboard. Once approved, the requester can see the reporter’s phone and email in My Item Requests. The admin sees the reporter’s contact details immediately after approval. Public report pages omit contact information. Admins can also add, update, and delete reports using Manage item reports.

New and existing reports accept JPG, PNG, or GIF photos up to 5 MB. The editor previews replacement photos and can remove the existing photo. Start the backend from the same working directory on restart so Spring continues serving its existing uploads folder.

Creating a lost or found report emails all registered addresses, including the reporter’s. Each address is sent an individual email with a link to the public report. Configure `APP_PUBLIC_URL` for the address recipients should open.

## Verification

- Build the frontend with `npm run build`.
- Run the focused backend tests on Windows with `.\mvnw.cmd "-Dtest=PasswordRecoveryTests" package` from `lostfound`. These tests use mocked database, Redis, and mail dependencies.
- Run the full Maven test suite with `.\mvnw.cmd test` using a configured test database. To verify recovery end to end, use a real Redis instance, a test inbox, and a registered test account. Verify email delivery, expiration, reset, and login with the new password. Regression-test registration OTP, regular and admin login, and item ownership using separate accounts.

## Feature audit

| Area | Source review |
| --- | --- |
| Account creation and login | Registration OTP, resend, session login and logout, and frontend role navigation are implemented. Registration still uses legacy text responses that should be converted to explicit HTTP statuses in its own change. |
| Password recovery | Implemented in the existing React pages with isolated, expiring Redis codes. Focused backend tests exercise the HTTP contract. Live mail delivery, expiration, and concurrency need integration verification. |
| Profile and signed-in password change | Profile editing, photo uploads, and authenticated password changes are implemented. The password update now validates a minimum length on the server. |
| Lost and found reports | Listing, detail, create, edit, delete, and My Items routes are present. Backend edit and delete handlers check ownership. Forms and uploads still need browser and integration coverage. |
| Administration | Dashboard counts and user directory are backed by session-guarded endpoints. Directory filtering by name, email, mobile, and role is implemented in React. Account edits, item moderation, and claims administration are absent. |
| Discovery and recovery | Users can submit item requests for admin review and access the reporter’s contact details once approved. New lost and found reports notify registered users by email. Categories, browse filters and formal handover tracking remain future work. |
| UI states | Several pages have loading, error, and empty states, and the CSS contains responsive breakpoints. Validate these states and mobile layouts in a browser. |

The repositories inspected use Spring Data methods. The React source inspected renders user content as text. These observations leave deployment security checks open, especially around cookie settings, CSRF, input validation, and user-uploaded files.

## Completion roadmap

1. **Verify the current release candidate.** Run the browser flows against the configured test services. Include lost and found CRUD, My Items, profile changes, admin statistics and user search, mobile layouts, and loading, error, and empty states.
2. **Close production security gaps.** Keep existing accounts working during a migration from reversible AES to BCrypt or Argon2. Possession of the current encryption key permits password recovery. Review admin bootstrapping and credential rotation, session cookie and CSRF protection, upload validation, and registration OTP handling before exposing the app.
3. **Deploy the verified build.** Serve the Vite output and Spring Boot API over HTTPS, preferably behind a same-origin reverse proxy with a React Router fallback. For a same-origin proxy under `/api`, build with `VITE_API_BASE_URL=/api` and strip the prefix before forwarding requests. Enable secure session cookies and give uploads persistent storage. Supply MySQL, Redis, SMTP, and application secrets through the host environment.
4. **Improve discovery and recovery.** The source has lost and found listings and report management. Item search, category and location filters, stronger match suggestions, ownership verification, and handover tracking are future work. Admin statistics and the directory are read-only. Item moderation and claim review are available in the admin dashboard.
