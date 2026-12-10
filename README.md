[![Build Status](https://github.com/fersuarezz/Novex/actions/workflows/test.yml/badge.svg)](https://github.com/fersuarezz/Novex/actions/workflows/test.yml)
[![Javadoc](https://img.shields.io/badge/%20-javadoc-blue)](https://fersuarezz.github.io/Novex/)
[![License: MIT](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)

# Novex: a platform for the integral management of sport clubs

<p align="center"><img src="docs/screenshots/hero-novex.svg" alt="Novex main menu on desktop and mobile" width="900"/></p>

Novex is a web application for running a sport club end to end: facilities, bookings, passes, courses,
staff, maintenance, monthly fees and auditing. It was developed by a team of four students for the a subject at university during 2 months.

It is a Spring Boot (Spring MVC) application with JSP views and a MariaDB database, and the whole stack (application
plus database) starts with a single Docker command.

## Features

| Area | What it does | Who uses it |
|---|---|---|
| **Facility map** | Live map of the club showing, for the current hour, which facilities are open, reserved, rented, hosting a course, under repair or closed | Admins, employees, members |
| **Bookings** | Book a facility with a pass (alone or with partners), with opening hours and a limit of 2 h per facility type in 24 h; cancel and view your bookings | Members |
| **Passes** | Buy pass packs per facility type (5, 10 or 20 uses, with age and family discounts) and see the remaining uses | Members |
| **Courses** | Create courses with schedule, capacity and instructor; members subscribe, with a waiting list and automatic cancellation of the bookings a course overlaps | Admins, members |
| **Staff** | Employees, teams, working hours and contracts; availability by facility and by team; absence requests with approval and coverage checks | Admins, employees |
| **Maintenance** | Tickets for incidents with automatic assignment, repair orders, and water measurements for pools | Admins, employees |
| **Billing** | Monthly fee receipts, SEPA direct-debit batches (export, bank response import, returned receipts) and invoices | Admins |
| **Company rentals** | Rent facilities to external companies, with deposit review | Admins |
| **Dashboard** | KPIs and charts to explore and compare periods and axes (revenue, bookings, incidents...) | Admins |
| **Audit** | Log of the actions made in the application, with filters, summaries and exports; external auditors get accounts that expire | Auditors, admins |

The interface is available in Spanish and English.

## Screenshots

| | |
|---|---|
| ![Facility map](docs/screenshots/captura-map-escritorio.svg) <br> **Facility map** | ![Booking](docs/screenshots/captura-booking-escritorio.svg) <br> **Booking a facility** |
| ![Passes](docs/screenshots/captura-passes-escritorio.svg) <br> **Passes** | ![Courses](docs/screenshots/captura-courses-escritorio.svg) <br> **Courses** |
| ![Employee availability](docs/screenshots/captura-availability-escritorio.svg) <br> **Employee availability** | ![Dashboard](docs/screenshots/captura-dashboard-escritorio.svg) <br> **Dashboard** |
| ![Audit log](docs/screenshots/captura-audit-log-escritorio.svg) <br> **Audit log** | ![Login](docs/screenshots/captura-login-escritorio.svg) <br> **Login** |

## Technologies

- **Java 17**
- **Spring Boot 4** with Spring MVC: controllers, dependency injection and configuration
- **JSP + JSTL** views, served by the embedded Tomcat of Spring Boot
- **Spring JDBC** (`JdbcTemplate`) for data access
- **MariaDB** database
- **SLF4J** (Logback) for logging
- **Lombok** for getters, setters and constructors
- **JUnit 6** and **Mockito** for testing
- **Maven** for build, tests and reports
- **Docker / Docker Compose** for deployment

## Deployment

### Quick start with Docker (single command)

Requirement: [Docker](https://docs.docker.com/get-docker/) (Docker Desktop on Windows/Mac). You do not need Java,
Maven or MariaDB installed.

From the project root:

```
docker compose up --build
```

When the console prints `Started Application`, open **http://localhost:8080**.

- The first run takes a few minutes: it downloads the images and compiles the project.
- Stop with `Ctrl+C` or `docker compose down`. Use `docker compose down -v` to also delete the database data.

The command starts two containers:

- `db`: MariaDB. It creates the `ips` database and the `ips` user (password `ips`) and, **the first time only** (while
  the `db-data` volume does not exist), runs `schema.sql` and `data.sql` to load the base sample data.
- `app`: the Spring Boot application, built with the `Dockerfile`. It waits until the database is ready.

If ports 8080 or 3306 are already in use, change them in the `ports` section of `docker-compose.yml` (3306 is only
needed to connect to the database from outside Docker, e.g. with DBeaver or HeidiSQL).

Pass types and prices (uses and base price) are read from [`config/passes.yml`](config/passes.yml), outside the
`.war`, so they can be changed between deployments without recompiling.

### Using the published images

After the tests pass, the CI builds the application image and publishes it to the GitHub Container Registry
(`ghcr.io/<owner>/<repo>`, in lowercase). There is a tag for each origin:

| Tag | Published when | Use it for |
|---|---|---|
| `dev` | every push to `dev` | the latest development build |
| `dev-<sha>` | every push to `dev` | that exact build (first 7 characters of the commit) |
| `stable` | a release is published | the latest release |
| `1.2.3`, `1.2` | a release `v1.2.3` is published | pinning an exact version (`1.2` follows the patch releases) |

Pre-releases only get the tag of their own version, never `stable`. To pin an image even more strictly, use its digest
(`image@sha256:...`), which is printed in the summary of each workflow run.

```
docker pull ghcr.io/<owner>/<repo>:stable
```

To run a published image with the database, use it in `docker-compose.yml` instead of building: replace `build: .` in
the `app` service with `image: ghcr.io/<owner>/<repo>:stable` (or `:dev`, or a version). If the package is private, run
`docker login ghcr.io` first.

### Running without Docker

Requirements: a Java 17 **JDK** (not a JRE), Maven (or an IDE with Maven support) and a MariaDB instance. The
easiest way to get the database is to start only its container:

```
docker compose up db
```

With a local MariaDB installation instead, create the databases and the user:

```sql
CREATE DATABASE ips CHARACTER SET utf8mb4;
CREATE DATABASE ips_test CHARACTER SET utf8mb4;
CREATE USER 'ips'@'localhost' IDENTIFIED BY 'ips';
GRANT ALL ON ips.* TO 'ips'@'localhost';
GRANT ALL ON ips_test.* TO 'ips'@'localhost';
```

The connection is configured in `src/main/resources/application.properties` (`spring.datasource.*`). The application
does not create the tables by itself (`spring.sql.init.mode=never`), so the first time, on an empty database, either run
it once with `--spring.sql.init.mode=always` (it runs `schema.sql` and `data.sql`; this recreates the data on every
start) or use the [developer tools](#developer-tools). Then:

- Run the application: `mvn spring-boot:run` and open http://localhost:8080
  (first time on an empty database: `mvn spring-boot:run -Dspring-boot.run.arguments=--spring.sql.init.mode=always`)
- Unit tests only: `mvn test`; all the tests: `mvn verify`
- Full build, including the Javadoc: `mvn install`
- Build the war without tests: `mvn package -DskipTests`, and run it with `java -jar target/IPS2026-PL41-*.war`
- Eclipse (with M2Eclipse): make sure Java SE 17 points to a JDK, run *Maven > Update Project* and then *Run As > Java
  Application* on `giis.ips.Application`.

### Developer tools

The developer tools (`/dev-tools`) are **off by default**: without them the application has no such pages or API, and
the menu does not link them. They are meant for development and are switched on with the `app.devtools.enabled`
property or, more handy, the `APP_DEVTOOLS_ENABLED` environment variable:

```
APP_DEVTOOLS_ENABLED=true mvn spring-boot:run
```

With Docker, set `APP_DEVTOOLS_ENABLED: "true"` in the `app` service of `docker-compose.yml`. Once on, a *Developer
tools* group appears in the side menu:

- **Database**: initialise the database with no data, or recreate it with the sample data (`data.sql`), and choose how
  users sign in (see [Test users](#test-users)).
- **Facilities**: create facility types and facilities, which the application itself does not manage.

The same operations are available as REST endpoints: `POST /api/dev-tools/reset`, `POST /api/dev-tools/load` and
`POST /api/dev-tools/login-mode`.

## Test users

There is a single data set, `src/main/resources/data.sql`, with a few users with descriptive e-mails and one of
everything: map, bookings, passes, courses, staff, incidents, fees, company rentals, dashboard and audit log.

The application has two ways of choosing the user, set with the `app.login.mode` property or the `APP_LOGIN_MODE`
environment variable (`DROPDOWN` by default):

- **`DROPDOWN`**: there is no password, and you pick the user from the profile selector of the side menu; without
  choosing one, the first administrator is used. Meant for development: anyone can act as anyone.
- **`LOGIN`**: users sign in at `/login` with their e-mail and password. Members, staff (administrators and
  employees) and external auditors can all sign in. Each user has **one password**, and signing in gives them **all the
  roles they have** (an administrator who is also a member sees the management screens and the member ones). In the
  sample data everyone uses `password123`. **Use this one for any deployment that is not a development machine.**

With the [developer tools](#developer-tools) on, the mode can also be switched while the application is running; it
goes back to the configured one on restart.

> **To try the sign-in with e-mail and password, start with the administrator:** start the application with
> `APP_LOGIN_MODE=LOGIN` (or `app.login.mode=LOGIN`), open http://localhost:8080 and sign in with
>
> | E-mail | Password |
> |---|---|
> | `administrador@admin.com` | `password123` |
>
> This account is both administrator and member, so it sees every management screen and also the member ones (passes,
> bookings). From there, *Employees* lets you create more staff accounts, each with its own password, and *Auditors*
> issues accounts for external auditors.

| Role | E-mail | Notes |
|---|---|---|
| Administrator and member (default profile) | `administrador@admin.com` | **Start here** to try the e-mail and password sign-in. Sees every management screen and also has passes and bookings |
| Administrator only | `administrador.secundario@admin.com` | Not a member, so no passes or bookings |
| Member | `socio.adulto@club.com` | Adult with passes of every type |
| Member | `socio.menor@club.com` | Minor, no family |
| Member | `socio.mayor@club.com` | Over 65 (age discount) |
| Member | `socio.familia@club.com` | Adult with a family (family discount) |
| Member | `socio.familia.menor@club.com` | Minor of that family |
| Member | `socio.sin.bonos@club.com` | Never bought a pass |
| Employee and member | `empleado.socio@club.com` | Reception team |
| Maintenance employees | `mantenimiento.norte1@club.com`, `mantenimiento.norte2@club.com`, `mantenimiento.sur1@club.com`, `mantenimiento.sur2@club.com` | Teams Mantenimiento Norte and Sur |
| Reception employees | `recepcion1@club.com`, `recepcion2@club.com` | Reception team |
| Instructors | `entrenador1@club.com`, `entrenador2@club.com` | Teach courses, no team |
| External auditor (sees only *Audit*) | `auditor@auditoria.com` | Account valid until 31 December 2027 |
| External auditor, expired | `auditor.caducado@auditoria.com` | Signing in says the account has expired |

In login mode a user acts with every role they have, so `administrador@admin.com` signs in as administrator and member
at once. An external auditor whose account has expired cannot sign in, unless they have another role.

The password belongs to the user, not to a role: registering as a member never changes the password of someone who
already has one (they have to give the current one), and an administrator or employee who is also a member uses the same
password for everything.

The sample data uses fixed dates, not relative to today, so what depends on "now" (the map, bookings, who is on shift,
the dashboard's *This month*) only looks right around **Wednesday 2 December 2026, 11:00–13:00**, which is when it was
designed for. At that moment the map shows a booking of the administrator, one of other members, a course, a rental to a
company and a facility under repair. The club is closed on Sundays and outside 08:00–22:00. To see it on that date
without touching your computer's clock, see [Taking the screenshots](#taking-the-screenshots).

## Project structure

The project follows a layered MVC architecture in the `giis.ips` package:

- `giis.ips.Application`: application entry point
- `giis.ips.controller`: web and API controllers (`@Controller`, `@RestController`) and the global error handler. They
  work with DTOs and services.
- `giis.ips.service`: business logic and validation (`@Service`). It defines the interfaces needed by the data layer.
- `giis.ips.repository`: implements the data access interfaces defined by the services (`@Repository`) using JDBC. It
  contains the entities.
- `giis.ips.domain`: what the application handles. `model` has the DTOs and enums, `exception` the business exceptions.
  It depends on no other layer.
- `giis.ips.security`: active profile in the session and role annotations
- `giis.ips.config`: Spring configuration

### Dependency inversion

The service needs data access but does not depend on how it is implemented: the interface (e.g. `UserDao`) lives in
`service` and `repository` implements it. So the repository depends on the service, never the other way round. This
allows:

- Testing the service layer with a mocked repository (Mockito).
- Replacing the repository implementation (e.g. JPA instead of JDBC) without touching the services.
- Keeping entities inside the `repository` package, so they are not exposed to services or controllers, which work
  with DTOs.

### Entities and DTOs

- Entities (`repository`): one database row each. They never leave the repository.
- DTOs (`model`): the data sent to the view or to the API.

### Folders

Standard Maven layout:

- `src/main/java`: application source code
- `src/main/resources`: configuration (`application.properties`), database scripts (`schema.sql`, `data.sql`) and
  messages (`messages_es.properties`, `messages_en.properties`)
- `src/main/webapp/WEB-INF/jsp`: JSP views (not directly reachable from the browser, only through controllers)
- `src/main/webapp/WEB-INF/tags`: reusable JSP tags
- `src/main/webapp/resources`: static files (styles, images, scripts)
- `src/test/java`, `src/test/resources`: tests and their configuration
- `docs`: data model diagrams (draw.io) and test plans
- `Dockerfile`, `docker-compose.yml`: build and run with Docker
- `target`: generated object code, war and reports

To add a new screen, add a controller method that returns the view name (e.g. `"examples/list"`) and the
corresponding JSP in `src/main/webapp/WEB-INF/jsp/examples/list.jsp`.

## Testing and reports

- Service tests with Mockito do not need a database.
- `@SpringBootTest` tests use the `ips_test` database configured in `src/test/resources/application.properties`, so
  they need MariaDB running. Each test starts from a known state loaded before running it.

Running Maven compiles, tests and writes the reports under `target`:

- `reports/testapidocs/index.html`: project Javadoc
- `reports/surefire.html`: standard unit test report
- `site/junit*`: report of all the tests in JUnit format
- `site/jacoco-ut`: code coverage reports

## Continuous integration

- `.github/workflows/test.yml`: on each push or pull request to `main`, builds the application and runs all the tests.
  It starts a MariaDB container with the `ips_test` database, so the tests that use the database also run. If you change
  the name, user or password of the test database, change them here and in `src/test/resources/application.properties`.
  After the tests, the `publish-image` job builds the Docker image and publishes it to `ghcr.io` (see
  [Using the published images](#using-the-published-images)): a push to `dev` publishes `dev`, and a published release
  publishes `stable` plus its version. The `GITHUB_TOKEN` is enough; no secrets to configure.
- `.github/workflows/pages.yml`: publishes the Javadoc to GitHub Pages when `main` is updated. The run fails if the
  repository is not configured for it, in which case it can be removed.
- `.github/dependabot.yml`: Dependabot opens a pull request when a dependency needs updating.

## Taking the screenshots

The sample data is designed for a specific moment (see [Test users](#test-users)), and the club is closed on Sundays,
so the screenshots should be taken with the clock set to Wednesday 2 December 2026, 11:00. To do it **without changing
your computer's clock**, [`docker-compose.screenshots.yml`](docker-compose.screenshots.yml) starts a separate copy of
the application whose Java process believes it is that date (using libfaketime inside the container, see
[`Dockerfile.screenshots`](Dockerfile.screenshots)). It has its own database volume, loaded with `data.sql`, and runs on
port **8081**, so it can run next to your normal stack. It also has the developer tools on, to switch to login mode.

```
docker compose -f docker-compose.yml -f docker-compose.screenshots.yml up --build -d
```

Then open http://localhost:8081. The screenshots are **vector images** (SVG, with no embedded bitmap), generated with the
scripts in [`docs/screenshots/tools`](docs/screenshots/tools), which come from the
[README-examples](https://github.com/TEWgijon/README-examples) repository (Chrome → PDF → SVG; its README explains how they work).
[`capturas.config.mjs`](docs/screenshots/tools/capturas.config.mjs) defines the screens and the profile each one is taken with:

| File | Screen | Profile |
|---|---|---|
| `captura-login-escritorio.svg` | `/login` (the script switches to login mode by itself) | none |
| `captura-map-escritorio.svg` | `/map` | Administrador Principal |
| `captura-booking-escritorio.svg` | *Activities > Bookings* (`/my-bookings/new`) | Socio Adulto |
| `captura-passes-escritorio.svg` | *Activities > Passes* (`/passes`) | Socio Adulto |
| `captura-courses-escritorio.svg` | *Activities > Courses* (`/courses`) | Administrador Principal |
| `captura-availability-escritorio.svg` | *Staff > Availability* (`/availability/facilities`) | Administrador Principal |
| `captura-dashboard-escritorio.svg` | `/dashboard` (default period, "This month") | Administrador Principal |
| `captura-audit-log-escritorio.svg` | *Audit > Action log* (`/audit/log`) | Auditor Externo |

Requirements: Node.js 20+, Google Chrome (or `CHROME_PATH`) and `pdftocairo` from Poppler (or `PDFTOCAIRO`). The map is
drawn as vectors from [OpenFreeMap](https://openfreemap.org/) data, so it needs an Internet connection. From the project root:

```
cd docs/screenshots/tools
npm install
BASE_URL=http://localhost:8081 node capturar.mjs capturas.config.mjs ..
```

It logs in as each profile, visits the screens above and hides the developer-tools links. The main image at the top
(`docs/screenshots/hero-novex.svg`, map screen on desktop and mobile) was made with the same tools, using the `capturas.novex.config.mjs`
example of README-examples.

To stop it and delete its data: `docker compose -f docker-compose.yml -f docker-compose.screenshots.yml down -v`.
To use another date, change `FAKE_NOW` in `docker-compose.screenshots.yml` (the data only makes sense around the date
it was designed for).

## Cite us

If you use this software, please cite it as below (the same metadata is in [`CITATION.cff`](CITATION.cff); GitHub shows a
*Cite this repository* button with it):

> Díaz Mendaña, D., Suárez Fernández, F., Rama García, M., & García Pernas, P. (2026). *Novex* (version 3.0.1) [Computer software]. https://github.com/fersuarezz/Novex

```bibtex
@software{DiazMendana2026Novex,
  author  = {Díaz Mendaña, Diego and Suárez Fernández, Fernando and Rama García, Mateo and García Pernas, Pablo},
  title   = {{Novex}},
  version = {3.0.1},
  year    = {2026},
  url     = {https://github.com/fersuarezz/Novex},
  license = {MIT}
}
```

## Authors and license

Developed by Diego Díaz Mendaña, Fernando Suárez Fernández, Mateo Rama García and Pablo García Pernas, from a project
template by the [Software Engineering Research Group (GIIS)](http://giis.uniovi.es/) of the University of Oviedo.

Released under the [MIT License](LICENSE).
