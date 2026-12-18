# BookCloud

**A personal reading shelf.** Catalogue your books, track what you are reading, and see your reading year at a glance.

[![CI](https://github.com/RenataArdito/BookCloud/actions/workflows/ci.yml/badge.svg)](https://github.com/RenataArdito/BookCloud/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-1f3a5f)
![Spring Boot 4.2](https://img.shields.io/badge/Spring_Boot-4.2-2d4a3e)
![PostgreSQL 18](https://img.shields.io/badge/PostgreSQL-18-23415f)

![The shelf, light theme](docs/images/shelf-light.png)

<p align="center">
  <img src="docs/images/book-detail-light.png" alt="Book detail page" width="49%">
  <img src="docs/images/insights-dark.png" alt="Insights page, dark theme" width="49%">
</p>
<p align="center">
  <img src="docs/images/add-book-mobile.png" alt="Add a book on a phone" width="24%">
  <img src="docs/images/shelf-mobile-dark.png" alt="Read tab on a phone, dark theme" width="24%">
</p>

<sub>Screenshots of the running app with the bundled demo data. Covers are fetched live from Open Library; the Pride and Prejudice cover above shows the typographic fallback used when a cover is unavailable.</sub>

---

## The problem

Keeping track of books usually ends up scattered across a notes app, a spreadsheet and memory: what you own, what you are halfway through, what you finished this year and what you thought of it. Big social reading platforms solve this, but come with feeds, ads and accounts you may not want.

## The solution

BookCloud is a focused, self-hostable web app for one reader's shelf. It started as a university cloud-computing project (a CRUD service on AWS) and was rebuilt into a complete product with a server-rendered UI, a documented REST API, a real database schema and a full test suite.

## Features

**Shelf**
- Grid of covers: the real cover from [Open Library](https://openlibrary.org/dev/docs/api/covers) when the book has an ISBN, and a typographic cover (title and author on a colour derived from the title) when it does not or the image fails to load.
- Search across title, author, publisher and ISBN (case-insensitive; hyphens in ISBNs are ignored).
- Filter by reading status (tabs with live counts) and genre; five sort orders, including "highest rated" and "recently finished" with unrated or unfinished books listed last.
- Pagination; every filter combination is a shareable URL, and unknown or malformed filter values fall back to the defaults instead of showing an error.

**Books**
- Reading workflow: *Want to read → Reading → Read*. Finishing a book records the date; moving it back clears it.
- 1–5 star rating and private notes.
- ISBN-10 and ISBN-13 checksum validation. ISBNs are stored as ISBN-13, so the same edition is detected as a duplicate whichever form is typed.
- Server-side validation with an accessible error summary that links to each field, and input preserved on errors.
- Delete with a confirmation dialog.

**Insights**
- Books on the shelf, books finished this year, pages read and average rating.
- Breakdown by status and by genre (each genre links to the filtered shelf), and the books currently being read.

**Quality of the interface**
- Responsive from 360 px phones to wide desktops; light and dark themes that follow the system setting.
- Works without JavaScript; scripts only add enhancements such as the confirmation dialog and auto-applying filters.
- No violations reported by axe-core 4.14 (WCAG 2.0/2.1/2.2 A and AA rules plus best practices) on eight pages in both themes: the shelf (all and filtered), empty search results, two book pages, the add form, insights and the 404 page. In a headless browser, the first Tab reaches the skip link, and the delete dialog opens and closes with Esc.

**API and integrations**
- REST API under `/api` with OpenAPI 3 docs and Swagger UI; errors use RFC 9457 `application/problem+json`.
- An AWS Lambda (`lambda/report`) that turns `GET /api/stats` into a reading report for API Gateway.

## Tech stack

| Layer | Technology |
|---|---|
| Language and runtime | Java 21 |
| Framework | Spring Boot 4.2 (Spring MVC, Spring Data JPA, Bean Validation, Actuator) |
| Views | Thymeleaf, hand-written CSS (custom properties, container queries), progressive-enhancement JavaScript |
| Database | PostgreSQL 18, schema managed by Flyway; H2 (PostgreSQL mode) for the zero-setup dev profile |
| API docs | springdoc-openapi (OpenAPI 3, Swagger UI) |
| Tests | JUnit 6, AssertJ, Mockito, MockMvc, HtmlUnit, embedded PostgreSQL ([zonky](https://github.com/zonkyio/embedded-postgres)), JaCoCo |
| Report function | Node.js 20+ AWS Lambda, no dependencies, tested with `node:test` |
| Delivery | Multi-stage Dockerfile, Docker Compose, GitHub Actions |
| Typography | Lora (display) and Inter (interface), self-hosted, SIL OFL 1.1 |

## Architecture

```mermaid
flowchart LR
    Browser["Browser<br/>(HTML pages)"] -->|GET / POST| Pages
    Client["API client"] -->|JSON| Api
    Browser -. cover images .-> OL[("Open Library<br/>Covers API")]

    subgraph App["Spring Boot application"]
        Pages["BookController<br/>Thymeleaf views"] --> Service
        Api["BookApiController<br/>/api/**"] --> Service
        Service["BookService<br/>use cases and rules"] --> Repo["BookRepository<br/>JPA + Specifications"]
        Filter["SecurityHeadersFilter"]
    end

    Repo --> DB[("PostgreSQL<br/>Flyway migrations")]
    Gateway["API Gateway<br/>GET /report"] --> Lambda["Report Lambda"] -->|GET /api/stats| Api
```

The application is a single deployable with a layered core:

```
src/main/java/cloud9/bookcloud
├── book/                 domain: entity, enums, validation, search, repository, service
│   ├── Book.java             state changes keep "finishedOn ⇔ status READ" true
│   ├── BookService.java      use cases (create, update, change status, delete, stats)
│   ├── BookSearch.java       search criteria → JPA Specification (escaped LIKE, ISBN match)
│   ├── BookSort.java         whitelisted orderings, portable "nulls last"
│   ├── Isbn.java             normalisation, checksum, ISBN-10 → ISBN-13
│   └── ...
├── config/               security headers, cross-site request filter, OpenAPI metadata
└── web/                  server-rendered pages (PRG pattern, flash messages, lenient query parsing)
    └── api/              REST controller, DTOs, RFC 9457 exception handling
src/main/resources
├── db/migration/         versioned schema (Flyway)
├── db/demo/              sample shelf, loaded only by the demo/dev profiles
├── templates/            Thymeleaf pages and reusable fragments
└── static/               CSS design system, icon sprite, fonts, ~100 lines of JavaScript
lambda/report/            AWS Lambda report function + tests
```

**Design decisions**
- **Server-rendered UI first.** Thymeleaf pages keep the app fast, indexable and usable without JavaScript, and the JSON API serves other clients. Both entry points share one validated input type (`BookInput`), so their rules cannot drift.
- **Database rules that back up the domain.** The schema enforces what the code assumes: a unique ISBN, valid status values, a rating between 1 and 5, positive page counts, and a finish date only on read books.
- **Flyway owns the schema.** Hibernate only validates it (`ddl-auto=validate`), so an entity that no longer matches the database stops the app at startup instead of drifting silently.
- **Tests against the real engine.** Integration tests run on an embedded PostgreSQL 18 started from Maven artifacts. They need no Docker and use the same SQL dialect as production.
- **Strict Content Security Policy.** The pages have no inline scripts or styles (even chart bars are SVG attributes), so the policy can be `script-src 'self'; style-src 'self'`.

## Data model

```mermaid
erDiagram
    BOOKS {
        bigint id PK "identity"
        varchar title "required, max 255"
        varchar author "required, max 255"
        varchar publisher "optional"
        varchar genre "required, one of 18 genres"
        int pages "optional, > 0"
        int publication_year "optional, 1450 to next year"
        varchar isbn UK "optional, canonical ISBN-13"
        varchar status "WANT_TO_READ, READING, READ"
        int rating "optional, 1 to 5"
        varchar notes "optional, max 2000"
        date finished_on "set only when status = READ"
        timestamptz created_at
        timestamptz updated_at
    }
```

Indexes on `status`, `genre` and `created_at` support the status tabs, the genre filter and the default ordering. The full definition is in [`V1__create_books.sql`](src/main/resources/db/migration/V1__create_books.sql).

## Getting started

**Prerequisite:** JDK 21. The Maven wrapper downloads Maven itself. Use `mvnw.cmd` instead of `./mvnw` on Windows.

### Option 1: zero setup (in-memory database and sample books)

```bash
git clone https://github.com/RenataArdito/BookCloud.git
cd BookCloud
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Open <http://localhost:8080>. The `dev` profile uses an in-memory H2 database in PostgreSQL mode, runs the same migrations and loads 12 sample books. Data is reset on every restart.

### Option 2: Docker Compose with PostgreSQL

```bash
cp .env.example .env          # then set DB_PASSWORD
docker compose up --build
```

Open <http://localhost:8080>. Data is kept in the `pgdata` volume. To start with the sample shelf, set `SPRING_PROFILES_ACTIVE=demo` in `.env`. The samples are only inserted while the shelf is empty.

### Option 3: run the jar against your own PostgreSQL

```bash
./mvnw package -DskipTests
DB_URL=jdbc:postgresql://localhost:5432/bookcloud DB_USERNAME=bookcloud DB_PASSWORD=... \
  java -jar target/bookcloud-1.0.0-SNAPSHOT.jar
```

Flyway creates the schema on first start.

### Configuration

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/bookcloud` | JDBC URL |
| `DB_USERNAME` | `bookcloud` | Database user |
| `DB_PASSWORD` | *(empty)* | Database password; required by Docker Compose |
| `PORT` | `8080` | HTTP port of the application |
| `APP_PORT` | `8080` | Host port published by Docker Compose |
| `SPRING_PROFILES_ACTIVE` | *(none)* | `dev` (H2 + samples) or `demo` (samples on any database) |

Useful URLs: shelf `/books`, insights `/insights`, Swagger UI `/api/docs/ui`, OpenAPI JSON `/api/docs`, health `/actuator/health`.

## REST API

| Method | Path | Description | Success |
|---|---|---|---|
| `GET` | `/api/books` | Search. Query: `q`, `status`, `genre`, `sort` (`RECENT`, `TITLE`, `AUTHOR`, `RATING`, `FINISHED`), `page` (0-based), `size` (1–100) | `200` |
| `GET` | `/api/books/{id}` | One book | `200` |
| `POST` | `/api/books` | Add a book | `201` + `Location` |
| `PUT` | `/api/books/{id}` | Replace a book's details | `200` |
| `PATCH` | `/api/books/{id}/status` | Move to another shelf: `{"status": "READ"}` | `200` |
| `DELETE` | `/api/books/{id}` | Remove a book | `204` |
| `GET` | `/api/stats` | Shelf statistics | `200` |

Error responses: `400` invalid input, `404` unknown book, `409` duplicate ISBN. All use `application/problem+json`.

**Add a book** (real responses from the `dev` profile)

```bash
curl -i http://localhost:8080/api/books \
  -H 'Content-Type: application/json' \
  -d '{"title":"The Hobbit","author":"J. R. R. Tolkien","genre":"FANTASY",
       "status":"READING","isbn":"978-0-547-92822-7","pages":300}'
```

```http
HTTP/1.1 201
Location: http://localhost:8080/api/books/13
Content-Type: application/json

{"id":13,"title":"The Hobbit","author":"J. R. R. Tolkien","publisher":null,"genre":"FANTASY","pages":300,
 "publicationYear":null,"isbn":"9780547928227","status":"READING","rating":null,"notes":null,"finishedOn":null,
 "coverUrl":"https://covers.openlibrary.org/b/isbn/9780547928227-M.jpg?default=false",
 "createdAt":"2026-12-17T23:15:50.161711300Z","updatedAt":"2026-12-17T23:15:50.161711300Z"}
```

**Duplicate edition.** *Dune* is already on the demo shelf as ISBN-13; sending its ISBN-10 is still caught:

```bash
curl -s http://localhost:8080/api/books -H 'Content-Type: application/json' \
  -d '{"title":"Dune","author":"Frank Herbert","genre":"SCIENCE_FICTION","isbn":"0-441-17271-7"}'
```

```json
{"detail":"A book with ISBN 9780441172719 is already on your shelf.","status":409,"title":"Duplicate ISBN",
 "errors":[{"message":"A book with ISBN 9780441172719 is already on your shelf.","field":"isbn"}]}
```

**Validation error**

```json
{"detail":"One or more fields are invalid.","status":400,"title":"Invalid book data",
 "errors":[{"message":"Ratings go from 1 to 5.","field":"rating"},{"message":"Enter a title.","field":"title"}]}
```

## Testing

```bash
./mvnw verify                          # all Java tests + JaCoCo report (target/site/jacoco/index.html)
cd lambda/report && npm test           # report Lambda
```

| Suite | What it covers |
|---|---|
| Unit | ISBN rules, domain invariants, validation messages, service rules (fixed `Clock`), search and URL building |
| Repository | Search, filters, ordering, pagination, aggregates and database constraints on real PostgreSQL 18 |
| Web | Every page and form flow through MockMvc: validation, PRG redirects, flash messages, XSS escaping, security headers |
| API | Status codes, JSON contract, RFC 9457 bodies, parameter validation, OpenAPI document |
| Error pages | Branded 404/400 pages and JSON errors on a real embedded server, with no stack traces leaked |
| UI | HtmlUnit drives a full reader journey (add with a mistake → fix → read → find by ISBN → remove) with JavaScript disabled |
| Profiles | `dev` on H2 and `demo` on PostgreSQL load the sample shelf exactly once |

At the time of writing the suite has 107 JUnit tests plus 6 Lambda tests, and JaCoCo reports 96.9% line and 89.9% branch coverage. Integration tests start an embedded PostgreSQL server; no Docker or local database is needed. CI ([`ci.yml`](.github/workflows/ci.yml)) runs the Java suite, the Lambda tests and a Docker image build on every push and pull request.

## Security

- **No secrets in the repository.** Credentials come from environment variables, `.env` is git-ignored and `.env.example` documents what is needed.
- **Validation on the server** for every write (HTML and JSON). Queries are built with JPA Criteria and bind parameters. User text in `LIKE` patterns is escaped, so `%` and `_` are matched literally.
- **Output encoding** by Thymeleaf; a test confirms that a `<script>` title renders as text.
- **Cross-site request protection:** with no login there is no session for a CSRF token to protect, so a filter rejects any write the browser labels as coming from another site (`Sec-Fetch-Site`). This stops a malicious page from submitting forms to an instance on localhost or a private network. API clients such as curl are unaffected.
- **Browser hardening:** strict CSP, `X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy` and `Permissions-Policy`.
- **Error pages** never include stack traces or exception messages. Actuator exposes only `/actuator/health`.
- **Container:** runs as an unprivileged user on a JRE-only image; the database is not published outside the Compose network by default.

> **Known limitation:** BookCloud has no authentication yet. It is designed as a single-reader shelf on a private network or behind an authenticating proxy. Do not expose it publicly as-is (see the roadmap).

## Original AWS deployment (course project)

The first version was deployed during the course on AWS: the Spring Boot container on **EC2 + Docker**, **Amazon RDS for PostgreSQL**, and **API Gateway** routing CRUD calls to the application and `/report` to a **Lambda** function. The current codebase keeps that shape, with the database URL and credentials now read from the environment and the Lambda reading `GET /api/stats` instead of parsing HTML.

![AWS architecture used in the 2025 course deployment](docs/images/aws-architecture-2025.png)

## Roadmap

- Authentication and per-reader shelves (Spring Security).
- Prefill the form from an ISBN lookup (Open Library Books API).
- CSV import and export.
- Yearly reading goals on the insights page.

## Credits

Originally built in the *Cloud Developing* course (2025/1) by **Andrea Cecilia Garcia** (AWS), **Caroline Begiato Cabral** (front-end, documentation), **Mariana Okamoto** (AWS) and **Renata Freire Ardito** (back-end, documentation). Refactored and redesigned in 2026: architecture, UI, REST API, tests and documentation.

Book covers are provided by [Open Library](https://openlibrary.org/) and remain the property of their publishers. Fonts: [Lora](https://fonts.google.com/specimen/Lora) and [Inter](https://rsms.me/inter/), SIL Open Font License 1.1 (license texts in `src/main/resources/static/fonts`).
