# Lost & Found

Lost & Found helps people report missing belongings, browse found items, and request contact when they spot a match. Administrators review requests before the reporter's email and phone number are shared with the requester.

**[Open the live frontend](https://lost-and-found-lime-phi.vercel.app/)**

![Lost & Found homepage with item search and report actions](docs/screenshots/home.jpeg)

## Features

- Search lost and found reports by item or location.
- Create, edit, and delete your own reports with optional photos. Manage them from your dashboard.
- Request contact from an item page and track approval in **My requests**.
- Create an account with email verification, manage your profile, and reset your password with an emailed code.
- Review contact requests and manage lost and found reports from the admin dashboard.
- Receive email alerts when new reports are posted.

## Screenshots

| Browse reports | Lost item details |
| --- | --- |
| ![Homepage with recent lost and found reports](docs/screenshots/browse-reports.jpeg) | ![Lost item details with a contact request panel](docs/screenshots/lost-item-details.jpeg) |
| **Dashboard** | **My items** |
| ![Account dashboard with report and request counts](docs/screenshots/dashboard.jpeg) | ![My Items page with lost and found report totals](docs/screenshots/my-items.jpeg) |
| **Sign in** | **Registration** |
| ![Sign-in page with password recovery link](docs/screenshots/sign-in.jpeg) | ![New account registration form](docs/screenshots/registration.jpeg) |

**Profile**

![Profile settings with the email address and phone number hidden](docs/screenshots/profile-redacted.png)

## Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | React, Vite, React Router, Axios |
| Backend | Java 17, Spring Boot, Maven |
| Data | MySQL for accounts and reports, Redis for verification codes |
| Email | Brevo HTTP API, with SMTP available for local development |
| Hosting | Vercel for the frontend, Render for the Docker backend |

## Run locally

Use Node.js 22.12 or newer, Java 17, MySQL, and Redis. Set the backend environment variables below before starting Spring Boot. Keep credentials outside the repository.

| Variable | Purpose |
| --- | --- |
| `SERVER_PORT` | Set to `9000` for the default local frontend connection. |
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | MySQL JDBC connection and credentials. |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Use `update` for a disposable development database or `validate` with an existing schema. |
| `SPRING_DATA_REDIS_URL` | Redis connection URL. Alternatively, configure `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PORT`, and `SPRING_DATA_REDIS_PASSWORD` as needed. |
| `APP_MAIL_BREVO_API_KEY`, `APP_MAIL_FROM`, `APP_MAIL_FROM_NAME` | Brevo API key, verified sender, and optional display name. |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | Settings for the SMTP fallback. Configure authentication and TLS for your provider. |
| `APP_CORS_ALLOWED_ORIGIN`, `APP_PUBLIC_URL` | Allowed frontend origin and base URL for links in notification emails. Use `http://localhost:5173` locally. |
| `VITE_API_BASE_URL` | Optional frontend API override. Defaults to `http://localhost:9000`. |

From the repository root, start the backend in PowerShell.

```powershell
cd lostfound
.\mvnw.cmd spring-boot:run
```

On macOS or Linux, use `./mvnw spring-boot:run` from the same directory.

Open a second terminal at the repository root to start the frontend.

```sh
npm ci
npm run dev
```

With schema validation enabled, provision the MySQL schema and apply the [item claims migration](lostfound/db/item-claims.sql) before starting the backend.

## Deployment

- **Vercel** builds the frontend with `VITE_API_BASE_URL=/api`. The [Vercel configuration](vercel.json) proxies API requests to Render under the frontend origin and serves direct links to React routes.
- **Render** builds the [backend Dockerfile](lostfound/Dockerfile) from the `lostfound` root directory on `main`. The container listens on Render's `PORT`. Configure hosted MySQL, Redis, and Brevo in Render's environment settings. Set `APP_CORS_ALLOWED_ORIGIN` and `APP_PUBLIC_URL` to the frontend origin. Use `ADMIN_EMAIL` and `ADMIN_PASSWORD` if provisioning an admin account.
- **Uploads** are stored on disk by default for local runs. The Render container stores new images in MySQL using the [uploaded photos schema](lostfound/src/main/resources/db/uploaded-photos.sql).

## Checks

Run `npm run lint` and `npm run build` from the repository root. Run `.\mvnw.cmd test` on Windows or `./mvnw test` on macOS and Linux from `lostfound`. The backend integration tests require a configured test database.
