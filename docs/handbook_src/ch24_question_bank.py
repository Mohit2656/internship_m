# Chapter 24: Comprehensive Viva & Technical Interview Question Bank (150+ Questions)

def get_content():
    return r"""
= Chapter 24: Comprehensive Viva & Technical Interview Question Bank

This chapter provides an exhaustive repository of *150+ real-world viva, project evaluation, and technical interview questions* derived directly from the Internship Management System (IMS) codebase and architecture. Every question is accompanied by an in-depth, technically rigorous, yet easy-to-understand explanation that equips you to defend the project before college external examiners, senior architects, and engineering interviewers.

== Category 1: Project Overview & Architecture (10 Questions)

=== Q1.1: What is the core problem that IMS solves, and why is an Excel sheet or Google Form insufficient?
*Answer:*
Traditional internship tracking relies on spreadsheets, Google Forms, or email threads. This approach suffers from five critical failure modes:
1. *Zero Verification of Attendance:* Students can claim they attended an internship office while actually being at home or on vacation. IMS enforces cryptographic Edge AI facial blink detection and strict mathematical GPS Haversine radius validation ($<= 200$m).
2. *Data Fragmentation & Desynchronization:* Mentors, departmental coordinators (III Cell), and students maintain divergent records. IMS provides a single source of truth across PostgreSQL with automated status reconciliation.
3. *Time-Theft & Retrospective Fabrication:* In manual systems, students submit a semester's worth of logbooks in the final week. IMS enforces daily cutoffs (12:00 NOON IST), locking previous days and automatically generating institutional absence records for non-submissions.
4. *Accreditation Compliance Nightmare:* NBA (National Board of Accreditation) and NAAC audits require tamper-evident attendance records, verified progress reports, and industry feedback. IMS maintains immutable audit logs and generates institutional PDF dossiers.
5. *Administrative Overhead:* Manually calculating working days, holidays, leaves, and attendance percentages across hundreds of students with different company workweeks (5-day vs 6-day) is mathematically error-prone. IMS automates calendar matrix calculations natively.

=== Q1.2: Explain the high-level architecture of IMS. Why did you choose a 3-tier architecture with an AI microservice?
*Answer:*
IMS employs a hybrid architectural pattern:
- *Tier 1 (Presentation):* Next.js 16 with React 19, TypeScript 5.8, and Tailwind CSS 4.1. It handles responsive UI rendering, client-side WebAssembly face mesh landmark tracking, and Leaflet interactive geofencing.
- *Tier 2 (Core Business Logic & Data Access):* Spring Boot 3.4.5 enterprise monolith running Java 17 LTS, secured by Spring Security 6 with stateless JWTs, Hibernate 6 JPA, and Flyway database migrations.
- *Tier 3 (Relational Persistence):* PostgreSQL 15+ relational database enforcing strict foreign keys, composite indexes, check constraints, and transactional consistency.
- *Sidecar Microservice (AI & NLP):* Node.js 22 + Fastify 5.6 microservice running ONNX Runtime Hugging Face Transformers (`oksomu/resume-ner` and `onnx-community/all-MiniLM-L6-v2-ONNX`).

*Why this design?*
Running heavy machine learning inference and tensor mathematics inside the JVM introduces large native memory overhead (JNI), garbage collection pauses, and startup latency. Isolating resume NER and semantic vector embeddings into a lightweight Fastify Node.js sidecar protects the core Spring Boot application's heap and enables independent scaling.

=== Q1.3: What are the three primary user roles in IMS, and what are their distinct responsibilities?
*Answer:*
1. *ROLE_STUDENT:* Registers internships, marks daily GPS/Edge AI attendance, logs daily tasks, submits weekly and monthly progress reports with site photographs, applies for company opportunities, and parses resumes.
2. *ROLE_MENTOR:* College faculty member assigned to a batch of students. Reviews and approves workplace GPS coordinates, monitors daily attendance in real time, approves or rejects late attendance permission requests, grades progress reports with rubric feedback, and monitors at-risk students.
3. *ROLE_ADMIN (III Cell Incharge):* Institutional administrator overseeing industry relations. Configures academic sessions, approves or terminates internships, manages mentor-student allocations, posts placement and internship opportunities, designs multi-criteria institutional reports, and exports official compliance dossiers (PDF/Excel/CSV).

=== Q1.4: How does IMS ensure backward compatibility and database schema evolution over time?
*Answer:*
IMS uses *Flyway Migration Engine* (`flyway-core`). Database migrations are versioned sequentially from `V1__init_schema.sql` through `V60__update_attendance_records.sql`.
- Every migration is an immutable SQL script stored in `src/main/resources/db/migration/`.
- On application boot, Flyway checks the `flyway_schema_history` table in PostgreSQL.
- It calculates an MD5/SHA-256 checksum of each migration script. If a historical script has been modified, the boot fails immediately to prevent schema drift.
- Flyway runs pending migrations inside a database transaction, guaranteeing that partial schema updates never leave the database in an inconsistent state.

=== Q1.5: How do the frontend and backend communicate, and how is network latency minimized?
*Answer:*
Communication is purely RESTful over HTTPS, exchanging JSON payloads. Latency is minimized through:
1. *HTTP Connection Keep-Alive and Pooling:* Reusing underlying TCP sockets.
2. *Next.js Server-Side Proxying & Edge Optimization:* Assets and bundles are compiled with Turbopack and chunk-split.
3. *Stateless Bearer JWTs:* Eliminates backend session store lookups (e.g., Redis or database session table queries) on every request.
4. *Selective Entity Graphs (`@EntityGraph`):* JPA endpoints fetch joined records in a single SQL query, preventing multiple HTTP/SQL round-trips.

=== Q1.6: What design patterns are used in the backend Spring Boot codebase?
*Answer:*
1. *Controller-Service-Repository Pattern (Layered Architecture):* Decouples HTTP handling, business logic, and database access.
2. *Data Transfer Object (DTO) Pattern:* Shields JPA entities from direct external exposure, preventing mass-assignment security vulnerabilities.
3. *Builder Pattern:* Used via Lombok `@Builder` for constructing complex immutable domain objects and API responses.
4. *Strategy / Provider Pattern:* Implemented in the Attendance verification pipeline, supporting both `EDGE_AI` (real-time camera) and `PHOTO_UPLOAD` (EXIF metadata verification).
5. *Observer / Event-Driven Pattern:* Spring `ApplicationEventPublisher` decouples notification generation (e.g., Attendance Marked -> Push Notification Created) from the core transactional write.
6. *Template Method Pattern:* Used by Spring's `JdbcTemplate` and Spring Data JPA internally for database resource management.

=== Q1.7: What is the purpose of the III Cell in an engineering institution?
*Answer:*
The *Industry Institute Interaction (III) Cell* (also referred to as the Training and Placement Cell or Internship Bureau) is the official institutional liaison between academia and industry. Its mandate includes:
- Vetting the authenticity and learning outcomes of company internships.
- Ensuring compliance with AICTE (All India Council for Technical Education) guidelines, which mandate minimum internship credits for undergraduate engineering degrees.
- Allocating faculty mentors to monitor student progress in industrial environments.
- Gathering industry supervisor feedback to assess Course Outcomes (COs) and Program Outcomes (POs) for NBA accreditation.

=== Q1.8: Why did you choose PostgreSQL over MongoDB or MySQL?
*Answer:*
1. *ACID Transactions & Financial-Grade Data Integrity:* Internship records, attendance submissions, and grade allocations require strict consistency. MongoDB's eventual consistency model risks race conditions in attendance cutoffs.
2. *Complex Relational Constraints:* IMS has over 20 interrelated tables with foreign key cascades, unique compound indexes (e.g., `(internship_id, attendance_date)` to prevent duplicate daily check-ins), and database-level `CHECK` constraints.
3. *Advanced JSONB Capabilities:* PostgreSQL provides native binary JSON support (`jsonb`), allowing IMS to store flexible dynamic structures (such as resume skill maps and report rubrics) while indexing them using GIN indexes.
4. *Mature Date/Time Arithmetic:* PostgreSQL provides robust `TIMESTAMPTZ` and `INTERVAL` calculations critical for timezone-aware (Asia/Kolkata) institutional scheduling.

=== Q1.9: What happens if the AI Microservice goes down? Does the entire IMS stop working?
*Answer:*
*No.* The system is designed with *graceful degradation (fault tolerance)*:
- Core operations—student logins, GPS attendance check-in, mentor reviews, progress report submissions, and admin exports—operate entirely on the Spring Boot backend and PostgreSQL.
- Only features requiring ML inference (Resume PDF skill extraction and semantic job matching) depend on the Fastify sidecar.
- If the AI service is unreachable, Spring Boot's HTTP client catches the connection timeout / 503 error, logs a warning, and returns a user-friendly error ("AI Parsing Service temporarily unavailable, manual skill entry enabled") without crashing the JVM or blocking the user.

=== Q1.10: How does IMS handle timezones? Why is UTC not used exclusively for attendance decisions?
*Answer:*
In distributed systems, servers typically store UTC timestamps. However, institutional attendance operates on *local calendar days*.
- If a student in Mumbai marks attendance on November 15 at 05:00 AM IST, the UTC timestamp is November 14, 23:30:00 UTC.
- A naive UTC date comparison would record the attendance against *November 14*, creating phantom absences or double submissions!
- *IMS Solution:* The database stores timestamps in UTC (`TIMESTAMPTZ`), but all institutional date boundaries, daily submission cutoffs (12:00 NOON), working schedule checks, and attendance aggregations are evaluated in the authoritative institutional timezone: `ZoneId.of("Asia/Kolkata")`.

---

== Category 2: Frontend & Client-Side Technologies (10 Questions)

=== Q2.1: Why did you choose Next.js App Router over Vite or Create React App?
*Answer:*
1. *Hybrid Rendering & Performance:* Next.js App Router enables React Server Components (RSC) for heavy static layouts and data fetching, drastically reducing the JavaScript bundle size sent to the client browser.
2. *Built-in File-System Routing & Nested Layouts:* IMS has deep hierarchical dashboards (`/student/...`, `/mentor/...`, `/admin/...`). Next.js nested layouts (`layout.tsx`) preserve navigation state and prevent unnecessary re-rendering of sidebars and headers.
3. *Route Handlers & API Proxying:* Next.js provides built-in server routes (`/api/...`) that act as a secure BFF (Backend For Frontend), handling HTTP-only cookie mediation and CORS abstraction.
4. *Production Readiness:* Built-in image optimization (`next/image`), font self-hosting (`next/font`), and automatic bundle splitting out of the box.

=== Q2.2: What is the difference between a Client Component and a Server Component in Next.js?
*Answer:*
- *Server Components (default in App Router):* Execute exclusively on the Node.js server. They never ship their JavaScript to the browser, have direct access to backend resources, and reduce client bundle size. However, they cannot use browser APIs, event listeners (`onClick`), or React state hooks (`useState`, `useEffect`).
- *Client Components (marked with `'use client'` at the top):* Pre-rendered on the server into HTML and then hydrated on the client. They have access to browser APIs (Camera, GPS `navigator.geolocation`, WebAssembly, LocalStorage) and React interactive hooks (`useState`, `useCallback`, `useRef`).
- In IMS, pages like `attendance/mark/page.tsx` are Client Components because they interact with device hardware (Webcam and Geolocation).

=== Q2.3: How does Leaflet work in Next.js without throwing `window is not defined` errors?
*Answer:*
Leaflet is an open-source mapping library that directly accesses browser DOM objects (`window`, `document`, `navigator`). In Next.js, Server Components run on the server where `window` does not exist, causing a server crash if Leaflet is imported statically.
*IMS Solution:*
We dynamically import the Leaflet map component using Next.js `dynamic()` with SSR disabled:
```typescript
const LeafletMap = dynamic(() => import('@/components/maps/AttendanceMap'), {
  ssr: false,
  loading: () => <div className="h-64 bg-slate-100 animate-pulse rounded" />
});
```
This guarantees that Leaflet is only loaded and executed in the client browser environment after hydration.

=== Q2.4: How does Tailwind CSS 4.1 differ from Tailwind CSS 3?
*Answer:*
Tailwind CSS 4.1 is a major architectural overhaul:
1. *Oxide Engine:* Built from the ground up in Rust, making compilation up to 10x faster.
2. *CSS-First Configuration:* Replaces `tailwind.config.js` with pure modern CSS `@theme` directives in `globals.css`.
3. *Native Container Queries and Cascade Layers:* Built-in support for modern CSS features without requiring additional third-party PostCSS plugins.
4. *Zero-Configuration Content Detection:* Automatically scans project files for class names without needing manual `content: []` path globs.

=== Q2.5: What is React Hydration, and how did you prevent Hydration Mismatch errors?
*Answer:*
*Hydration* is the process where React in the client browser attaches event listeners and state management to the static HTML received from the server.
*Hydration Mismatch* occurs when the HTML generated on the server differs from the HTML generated during the initial client render (for example, displaying `new Date().toLocaleTimeString()` or reading `localStorage`).
*IMS Prevention Techniques:*
1. Utilizing `useEffect` to ensure date/time formatting only runs on the client after mount.
2. Using `suppressHydrationWarning` on elements that render browser-specific timestamps.
3. Ensuring consistent server and client fallback states using loading skeletons.

=== Q2.6: Explain how the webcam video stream is captured and rendered in HTML5.
*Answer:*
The client calls `navigator.mediaDevices.getUserMedia({ video: { facingMode: 'user', width: 640, height: 480 } })`.
- This returns a `MediaStream` object representing the live hardware camera feed.
- The stream is assigned to the `srcObject` property of an HTML5 `<video autoPlay playsInline muted ref={videoRef} />` element.
- When capturing a frame or running MediaPipe inference, the video frame is drawn onto an in-memory offscreen HTML5 `<canvas>` using `canvasContext.drawImage(video, 0, 0, width, height)`.

=== Q2.7: How is state managed across the Next.js application?
*Answer:*
IMS uses a multi-tiered state management strategy:
1. *Local Component State (`useState`, `useReducer`):* Used for form inputs, modal visibility, and camera capture states.
2. *Global Authentication State (React Context API):* `AuthContext` provides the current user profile, role permissions, and token refresh mechanisms across the component tree.
3. *Server State & Caching:* Managed via SWR / custom hooks with revalidation triggers, caching API responses while keeping the UI responsive.
4. *URL Query Parameters:* Used for filters, pagination, and active tabs (`?tab=weekly&page=1`), enabling bookmarkable and shareable dashboard views.

=== Q2.8: How is the GPS location acquired on the client device?
*Answer:*
Via the HTML5 Geolocation API:
```typescript
navigator.geolocation.getCurrentPosition(
  (position) => {
    const { latitude, longitude, accuracy } = position.coords;
    // Accuracy is in meters representing 95% confidence radius
  },
  (error) => { /* Handle PERMISSION_DENIED, POSITION_UNAVAILABLE, TIMEOUT */ },
  { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
);
```
`enableHighAccuracy: true` forces the device to query GPS satellites and Wi-Fi triangulation rather than coarse IP-based geolocation.

=== Q2.9: What is the purpose of TypeScript in this project, and what are strict type checks?
*Answer:*
TypeScript adds compile-time static typing to JavaScript. In IMS:
- Strict null checks (`strictNullChecks: true`) prevent `Cannot read property of undefined` runtime crashes.
- Shared interfaces match backend Java DTOs (`InternshipDTO`, `AttendanceRecordDTO`, `ReportDTO`), ensuring end-to-end type safety.
- Discriminated unions (`type Status = 'PENDING' | 'APPROVED' | 'REJECTED'`) eliminate invalid state transitions at compile time.

=== Q2.10: How does the client handle responsive design across desktop, tablet, and mobile?
*Answer:*
Tailwind CSS mobile-first utility classes (`sm:`, `md:`, `lg:`, `xl:`) are used:
- Mobile viewports display collapsible hamburger navigation drawers, single-column summary cards, and stacked camera feeds.
- Desktop viewports display multi-column statistical grids, side-by-side Leaflet geofence visualizers, and comprehensive data tables with sticky headers.

---

== Category 3: Backend & Java/Spring Boot (10 Questions)

=== Q3.1: What is Inversion of Control (IoC) and Dependency Injection (DI) in Spring Boot?
*Answer:*
- *Inversion of Control (IoC):* A software design principle where the control of object creation, configuration, and lifecycle is transferred from the individual application classes to a central container (the Spring IoC Container).
- *Dependency Injection (DI):* The concrete design pattern used to implement IoC. Instead of a class instantiating its own dependencies using `new AttendanceService()`, the container injects required dependencies at runtime.
- *In IMS:* Constructor injection is strictly enforced (using Lombok `@RequiredArgsConstructor`). This ensures dependencies are immutable (`final`), eliminates `NullPointerException` risks, and makes classes easily testable with mock objects.

=== Q3.2: What is the Spring Boot Bean lifecycle?
*Answer:*
1. *Instantiation:* The IoC container creates the bean instance via constructor reflection.
2. *Populate Properties:* Dependencies are injected into fields/constructors.
3. *Aware Interfaces:* Calls `BeanNameAware`, `BeanFactoryAware`, etc.
4. *BeanPostProcessor (Pre-Initialization):* Methods like `postProcessBeforeInitialization` execute.
5. *Initialization:* `@PostConstruct` annotated methods or `InitializingBean.afterPropertiesSet()` are executed.
6. *BeanPostProcessor (Post-Initialization):* AOP proxies (for `@Transactional`, `@PreAuthorize`) wrap the bean.
7. *Ready:* The bean is live in the `ApplicationContext` and ready for use.
8. *Destruction:* On container shutdown, `@PreDestroy` or `DisposableBean.destroy()` clean up resources (e.g., database connection pools).

=== Q3.3: What is the difference between `@Component`, `@Service`, and `@Repository`?
*Answer:*
All three are meta-annotations derived from Spring's `@Component` stereotype, marking a class for automatic component scanning:
- `@Component`: General-purpose Spring-managed bean.
- `@Service`: Denotes a class holding business logic, transaction boundaries, and orchestration.
- `@Repository`: Denotes a Data Access Object (DAO). In addition to bean registration, it activates Spring's automatic persistence exception translation, catching native database exceptions (like PostgreSQL `SQLException`) and translating them into Spring's unified `DataAccessException` hierarchy.

=== Q3.4: How does Spring Boot auto-configuration work under the hood?
*Answer:*
Spring Boot's `@SpringBootApplication` includes `@EnableAutoConfiguration`.
- On startup, it inspects the classpath for libraries (e.g., PostgreSQL driver, Flyway, Spring Security).
- It reads `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
- Conditional annotations evaluate environmental conditions:
  - `@ConditionalOnClass`: Configures DataSource beans only if `javax.sql.DataSource` is on the classpath.
  - `@ConditionalOnMissingBean`: Provides default implementations only if the developer hasn't declared a custom bean.
  - `@ConditionalOnProperty`: Enables features based on `application.properties` flags.

=== Q3.5: What is the difference between JDK dynamic proxies and CGLIB proxies in Spring?
*Answer:*
- *JDK Dynamic Proxies:* Built into the Java platform (`java.lang.reflect.Proxy`). They can only proxy classes that implement an interface (e.g., Spring Data JPA repositories extending `JpaRepository`).
- *CGLIB (Code Generation Library) Proxies:* Generates bytecode at runtime by creating a subclass of the target class. Used when proxying concrete classes without interfaces.
- Spring Boot 3 uses CGLIB by default for AOP features (like `@Transactional`) to allow proxying of concrete service classes.

=== Q3.6: How does `@Transactional` work, and what are its common failure modes?
*Answer:*
`@Transactional` uses Spring AOP to wrap the annotated method in an interceptor:
1. Opens a database connection/transaction.
2. Executes the method body.
3. If no unhandled exception occurs, commits the transaction.
4. If an unchecked exception (`RuntimeException` or `Error`) is thrown, rolls back the transaction.

*Common Failure Modes:*
1. *Self-Invocation Bug:* Calling a `@Transactional` method from another method *within the same class* (`this.methodB()`) bypasses the Spring proxy, so no transaction is opened!
2. *Checked Exceptions:* By default, checked exceptions (`Exception`, `IOException`) do *not* trigger rollback unless explicitly declared: `@Transactional(rollbackFor = Exception.class)`.
3. *Non-public Methods:* Placing `@Transactional` on `private` or `protected` methods is ignored by default proxying.

=== Q3.7: What is the N+1 Query Problem in Hibernate, and how did you resolve it in IMS?
*Answer:*
*The Problem:* When querying a parent entity (e.g., 50 `Internship` entities) that has a `@ManyToOne` or `@OneToMany` relationship with `Student` and `Company`:
- Hibernate executes 1 query to fetch the 50 internships.
- Then, while iterating through the list, Hibernate executes 1 separate query for *each* internship to fetch its associated student (50 queries).
- Total: $1 + 50 = 51$ queries, severely degrading database performance.

*IMS Solution:*
We eliminated N+1 queries using JPA *Entity Graphs* (`@EntityGraph`) and `JOIN FETCH` queries:
```java
@EntityGraph(attributePaths = {"student", "company", "mentor")
List<Internship> findAllWithDetailsByStatus(InternshipStatus status);
```
This forces Hibernate to generate a single SQL `LEFT OUTER JOIN`, loading all parent and child entities in exactly one database trip.

=== Q3.8: What is the difference between JPA and Hibernate?
*Answer:*
- *JPA (Jakarta Persistence API):* A Java specification/standard that defines interfaces, annotations (`@Entity`, `@Table`, `@Id`), and rules for Object-Relational Mapping (ORM). JPA contains no executable code.
- *Hibernate:* The concrete implementation (ORM provider) of the JPA specification. Hibernate implements all JPA interfaces and provides additional proprietary features (e.g., second-level caching, specific batching algorithms, custom types).

=== Q3.9: Explain Java 17 features utilized in the IMS backend.
*Answer:*
1. *Records (`record`):* Immutable data carriers used for DTOs and API responses. Eliminates boilerplate constructors, getters, `equals()`, `hashCode()`, and `toString()`.
2. *Pattern Matching for `switch` and `instanceof`:* Simplifies complex attendance status branching and exception handling without verbose casting.
3. *Text Blocks (`triple-quotes`):* Used for multi-line SQL queries, JSON templates, and system prompt formatting.
4. *Sealed Classes & Interfaces:* Restricts class inheritance hierarchies for domain event modeling.
5. *Enhanced Garbage Collection:* Uses ZGC / G1GC improvements native to Java 17 for low-latency memory management.

=== Q3.10: How are PDF documents generated dynamically in the backend?
*Answer:*
IMS uses *Apache PDFBox 2.0.32*:
- A `PDDocument` is instantiated in memory.
- Pages (`PDPage`) are appended with standard A4 dimensions (`PDRectangle.A4`).
- Content streams (`PDPageContentStream`) draw vector graphics, institutional borders, and text strings using calibrated TrueType fonts.
- Tables and progress report photos are placed using explicit Cartesian coordinate calculations $(X, Y)$, preventing text overlapping.
- The document is converted to a byte array (`ByteArrayOutputStream`) and streamed over HTTP with `Content-Type: application/pdf` and `Content-Disposition: inline; filename=report.pdf`.

---

== Category 4: Security, Authentication & Authorization (10 Questions)

=== Q4.1: How does stateless JWT authentication work in IMS?
*Answer:*
1. *Authentication:* The user submits email and password to `/api/auth/login`.
2. *Verification:* Spring Security verifies credentials against BCrypt hashes in PostgreSQL.
3. *Token Minting:* On success, the backend mints a signed JSON Web Token (JWT) containing `sub` (user email), `role` (`ROLE_STUDENT`), `token_version` (integer), `iat` (issued at), and `exp` (expiration, e.g., 24 hours).
4. *Signing:* Signed using HMAC-SHA256 (`HS256`) with a 256-bit cryptographically secure secret key.
5. *Request Propagation:* The client includes the token in the HTTP `Authorization: Bearer <token>` header for subsequent requests.
6. *Filter Validation:* A custom `JwtAuthenticationFilter` intercepts the request, validates the signature, extracts user claims, checks token version against the DB, and sets the `SecurityContextHolder`.

=== Q4.2: How do you invalidate a stateless JWT before its expiration date (e.g., on logout or password change)?
*Answer:*
Stateless JWTs cannot be "deleted" from the client without cooperation. To achieve true server-side invalidation without maintaining an expensive Redis blacklist of millions of tokens, IMS implements the *Token Version Pattern*:
1. The `users` table contains an integer column: `token_version INT DEFAULT 1`.
2. The `token_version` is embedded as a custom claim inside the JWT payload during login.
3. When `JwtAuthenticationFilter` verifies incoming requests, it compares the JWT's `token_version` claim with the user's current `token_version` in the database.
4. *Instant Invalidation:* When a user clicks "Logout" or changes their password, the backend executes:
   `UPDATE users SET token_version = token_version + 1 WHERE id = :userId;`
5. All previously issued tokens now have an outdated version and are instantly rejected (401 Unauthorized), achieving immediate revocation across all devices!

=== Q4.3: Why is BCrypt used for password hashing, and why is plain SHA-256 forbidden?
*Answer:*
- *SHA-256 is a fast cryptographic hash function:* Modern GPUs can compute billions of SHA-256 hashes per second. Attackers with leaked database dumps can crack unsalted or salted SHA-256 passwords using brute-force rainbow tables in minutes.
- *BCrypt is an adaptive, deliberately slow key-derivation function:*
  1. *Automatic Salt Generation:* Embeds a unique 16-byte cryptographically random salt into the output string, defeating rainbow table attacks.
  2. *Configurable Work Factor (Cost):* IMS uses cost factor 12 ($2^{12} = 4096$ key expansion iterations). This forces an intentional computation delay (~250ms per hash), making offline brute-force attacks computationally and financially impossible.

=== Q4.4: How does Spring Security enforce Role-Based Access Control (RBAC)?
*Answer:*
RBAC is enforced at two distinct architectural levels:
1. *HTTP Filter Security Matchers:*
   In `SecurityConfig.java`, ant-matchers secure URL endpoints:
   ```java
   .requestMatchers("/api/admin/*").hasRole("ADMIN")
   .requestMatchers("/api/mentor/*").hasRole("MENTOR")
   .requestMatchers("/api/student/*").hasRole("STUDENT")
   ```
2. *Method-Level Security:*
   Enabled via `@EnableMethodSecurity`. Methods in service and controller classes are annotated with `@PreAuthorize("hasRole('ADMIN') or #studentId == authentication.principal.id")`, ensuring defense-in-depth even if URL routing rules are modified.

=== Q4.5: What is Cross-Site Scripting (XSS), and how does IMS prevent it?
*Answer:*
*XSS:* An attack where malicious JavaScript is injected into trusted web applications and executed in the victim's browser.
*Prevention in IMS:*
1. *React JSX Auto-Escaping:* React automatically escapes all string variables rendered in JSX before inserting them into the DOM, neutralizing `<script>` tags.
2. *Sanitization of Rich Text:* Input fields that allow HTML formatting (e.g., report descriptions) are scrubbed using HTML sanitizers before persistence.
3. *Content Security Policy (CSP):* HTTP response headers restrict script execution sources to trusted origins.

=== Q4.6: What is Cross-Site Request Forgery (CSRF), and why is CSRF disabled in our stateless API?
*Answer:*
*CSRF:* An attack that tricks an authenticated user's browser into executing an unauthorized action on a web application where the user is currently authenticated via ambient credentials (like automatic session cookies).
*Why CSRF is disabled (`csrf.disable()`) in IMS:*
IMS uses stateless JWT authentication sent via the custom HTTP `Authorization: Bearer <token>` header. Browsers *never* automatically attach custom headers across cross-origin requests; only the client-side JavaScript application can explicitly read and attach the header. Therefore, cross-site forgery is structurally impossible for bearer-token-protected endpoints.

=== Q4.7: What is SQL Injection, and how does Hibernate/JPA prevent it?
*Answer:*
*SQL Injection:* Occurs when untrusted user input is directly concatenated into a dynamic SQL query string, allowing an attacker to manipulate query syntax and execute arbitrary commands.
*Prevention in IMS:*
1. *Parameterized Queries:* Spring Data JPA and Hibernate strictly use JDBC `PreparedStatement` with placeholder parameters (`:param` or `?1`).
2. *Separation of Code and Data:* The database engine compiles the SQL query plan *before* inserting parameter values. The parameters are treated strictly as literal data, never as executable SQL tokens, completely neutralizing injection.

=== Q4.8: What is CORS, and how is it configured in the backend?
*Answer:*
*CORS (Cross-Origin Resource Sharing):* A browser security mechanism that restricts web pages running on one origin (domain/port) from making HTTP requests to a different origin.
*In IMS:*
The frontend runs on `http://localhost:3000` while the backend runs on `http://localhost:8080`.
The Spring Boot backend configures a `CorsConfigurationSource` bean explicitly whitelisting:
- Allowed Origins: `http://localhost:3000`, institutional domain.
- Allowed Methods: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`.
- Allowed Headers: `Authorization`, `Content-Type`, `X-Requested-With`.
- Exposed Headers: `Content-Disposition` (essential for client PDF download filenames).

=== Q4.9: What is IDOR (Insecure Direct Object Reference), and how does IMS prevent it?
*Answer:*
*IDOR:* Occurs when an API endpoint accepts an object ID directly from user input (e.g., `/api/student/reports/55`) and fetches the record without checking whether the authenticated user actually owns that object. A malicious student could change `55` to `56` and view a peer's private report!
*IMS Prevention:*
Every service query joins with the authenticated user ID extracted from `SecurityContextHolder`:
```java
reportRepository.findByIdAndInternshipStudentUserEmail(reportId, currentUserEmail)
  .orElseThrow(() -> new AccessDeniedException("Unauthorized access to report"));
```
Even if a valid `reportId` is supplied, access is strictly rejected if ownership verification fails.

=== Q4.10: How are sensitive credentials (database passwords, JWT secret keys) managed?
*Answer:*
1. *Zero Hardcoding:* Secrets are never committed to Git source control.
2. *Environment Variables:* Configured via `System.getenv()` or `application.properties` placeholders:
   `jwt.secret=${JWT_SECRET:default_dev_secret_never_use_in_production}`
3. *Gitignore:* `.env`, `.env.local`, and credential files are registered in `.gitignore`.

---

== Category 5: Attendance Subsystem & Mathematics (15 Questions)

=== Q5.1: State the exact Haversine Formula and explain what each variable represents.
*Answer:*
The Haversine formula calculates the great-circle distance between two points on the surface of a sphere given their geographical latitudes and longitudes:
$ d = 2 R dot arcsin(sqrt(sin^2((Delta phi) / 2) + cos(phi_1) cos(phi_2) sin^2((Delta lambda) / 2))) $
*Variables:*
- $phi_1, phi_2$: Latitude of Point 1 (Student) and Point 2 (Workplace) in *radians* (radians = degrees $times pi / 180$).
- $Delta phi = phi_2 - phi_1$: Difference in latitude (radians).
- $Delta lambda = lambda_2 - lambda_1$: Difference in longitude (radians).
- $R$: Mean radius of the Earth, defined in IMS as exactly $6,371,000$ meters ($6,371$ km).
- $d$: Surface distance between the two coordinates in meters.

=== Q5.2: What is the maximum allowable GPS distance in IMS, and why was this threshold selected?
*Answer:*
- *Threshold:* $<= 200.0$ meters.
- *Reasoning:* A strict threshold (like 10 or 20 meters) causes false rejections because commercial smartphone GPS has inherent atmospheric signal jitter, multipath reflections from tall office buildings, and Wi-Fi triangulation inaccuracies. A 200-meter radius safely accommodates indoor office seating, parking structures, and hardware GPS inaccuracy while strictly preventing off-site fraud (such as marking attendance from a dormitory miles away).

=== Q5.3: Why does IMS reject a submission if `gpsAccuracy > 200` meters?
*Answer:*
The HTML5 Geolocation API returns an `accuracy` radius representing a 95% confidence circle.
- If a student is indoors with GPS blocked by concrete, the phone may fall back to cellular tower triangulation, yielding an accuracy circle of $1,500$ meters.
- Under such poor accuracy, the calculated center coordinate could happen to fall within the 200m office fence purely by chance, or vice versa!
- To preserve data integrity, IMS strictly requires `gpsAccuracy <= 200.0m`. If accuracy is worse, the submission is rejected with: *"GPS signal too weak. Please move closer to a window or outdoors to acquire satellite lock."*

=== Q5.4: How does IMS detect GPS spoofing or mock location apps?
*Answer:*
1. *Hardware Integrity Flags:* On supported Android/iOS browsers, the API checks `position.coords.isMock` or mock provider flags.
2. *Location Age Verification:* IMS checks `position.timestamp`. If the location fix is older than 300 seconds (5 minutes), it is rejected as a cached replay.
3. *Impossible Speed Check:* If a student marks attendance in Delhi at 09:00 AM and in Bangalore at 09:30 AM, the calculated velocity exceeds supersonic aircraft speed ($> 1000 " km/h"$), triggering automatic fraud rejection.
4. *Edge AI Multi-Modal Pairing:* GPS cannot be submitted in isolation; it must be paired with live camera facial blink detection or verified EXIF camera hardware metadata.

=== Q5.5: Explain the Eye Aspect Ratio (EAR) formula used in Face Liveness Detection.
*Answer:*
Google MediaPipe Face Mesh detects 468 facial landmarks. For each eye, 6 specific landmark points are monitored:
$ "EAR" = (norm(p_2 - p_6) + norm(p_3 - p_5)) / (2 dot norm(p_1 - p_4)) $
*Where:*
- $p_1, p_4$ are the horizontal corner landmarks (inner and outer canthi).
- $p_2, p_6$ and $p_3, p_5$ are the two pairs of vertical eyelid landmarks.
- *Blink Mechanics:*
  - Open Eye: EAR is typically between $0.28$ and $0.35$.
  - Closed Eye (Blink): Eyelids touch, causing vertical distance to collapse to zero ($"EAR" < 0.20$).
  - IMS registers a verified blink when EAR drops below $0.20$ and rebounds above $0.25$ within 400 milliseconds, defeating static paper photographs and digital screen replays.

=== Q5.6: What is EXIF metadata, and how does backend photo verification work?
*Answer:*
*EXIF (Exchangeable Image File Format):* Metadata embedded inside JPEG/HEIC image headers by digital cameras and smartphones.
*Backend Verification Pipeline:*
1. Student uploads an attendance photo.
2. Spring Boot backend reads image binary using Drew Noakes `metadata-extractor 2.19.0`.
3. Extracts `ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL`.
4. Extracts GPS latitude, longitude, and reference bearings from `GpsDirectory`.
5. *Tamper Check:* Compares photo capture date with the selected attendance date. If the photo was taken yesterday or two weeks ago, it is rejected.
6. Compares photo GPS coordinates against registered workplace coordinates using Haversine ($d <= 200$m).

=== Q5.7: What is the daily attendance submission cutoff time, and what happens at that time?
*Answer:*
- *Cutoff Time:* 12:00 NOON (`Asia/Kolkata` timezone).
- *Action:* Students must submit their daily attendance between 06:00 AM and 12:00 NOON.
- At 12:00 NOON, a Spring Boot scheduled cron job (`@Scheduled(cron = "0 0 12 * * ?", zone = "Asia/Kolkata")`) executes.
- It scans all `ONGOING` internships. For every student who has not marked attendance or applied for leave by 12:00 NOON on an applicable working day, the system automatically inserts an `ABSENT` attendance record with verification source `SYSTEM_AUTOMATIC`.

=== Q5.8: How does IMS handle 5-day, 6-day, and 7-day company work schedules?
*Answer:*
Each internship registration defines a `Company Working Schedule`:
- Stored as `working_days_per_week` (e.g., 5 or 6) and a comma-separated list `working_days_list` (e.g., `"MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY"`).
- When evaluating attendance eligibility or calculating statistics for any date $D$:
  1. The system checks if $D$'s day of the week (e.g., `SATURDAY`) is in the registered schedule.
  2. If it is NOT a working day (e.g., Saturday in a 5-day company), no attendance is expected, and the student cannot be penalized as absent.
  3. If the company operates on a 6-day schedule, Saturday is an expected working day.

=== Q5.9: What is the difference between a `COMPANY_HOLIDAY` and an `EXTRA_WORKDAY` exception?
*Answer:*
Stored in the `attendance_exceptions` table:
1. `COMPANY_HOLIDAY`: Overrides a regular working day. For example, Diwali on a Wednesday. Although Wednesday is normally a working day, this exception marks the day as a non-working holiday. No attendance is required, and expected working days decrease by 1.
2. `EXTRA_WORKDAY`: Overrides a regular non-working day. For example, a company asks interns to work on Sunday for a major server migration. This exception transforms Sunday into an expected working day. Expected working days increase by 1, and attendance must be marked.

=== Q5.10: How does IMS calculate Total Applicable Working Days? Write the formula.
*Answer:*
$ "Working Days" = sum_(d="Start")^(min("Today", "End")) (bold(1)_"Schedule"(d) dot (1 - bold(1)_"Holiday"(d)) + bold(1)_"Extra"(d)) $
*Where:*
- $bold(1)_"Schedule"(d) = 1$ if day $d$'s weekday is in `working_days_list`, else $0$.
- $bold(1)_"Holiday"(d) = 1$ if date $d$ has an active `COMPANY_HOLIDAY` exception, else $0$.
- $bold(1)_"Extra"(d) = 1$ if date $d$ has an active `EXTRA_WORKDAY` exception and is not already in schedule, else $0$.

=== Q5.11: How is the Attendance Percentage calculated?
*Answer:*
$ "Attendance %" = ("PRESENT" + 0.5 times "HALF_DAY") / "Expected Working Days" times 100 $
- If $"Expected Working Days" == 0$, percentage defaults to $0.0%$.
- Approved `LEAVE` days do not count as present days, but institutional policies can configure whether approved leaves reduce the denominator or count as excused absences.

=== Q5.12: What is the "Self-Purge" mechanism for automatic absences?
*Answer:*
If a student's network was down before 12:00 NOON, the automatic job marks them `ABSENT`.
However, if the mentor later approves a *Late Attendance Permission* or if the student successfully submits an approved attendance correction with proof:
- The system replaces the automated `ABSENT` record with the newly approved `PRESENT` record.
- The automated record is updated or soft-deleted, preventing ghost absences from distorting semester totals.

=== Q5.13: How is attendance consistency maintained across Student, Mentor, and III Cell dashboards?
*Answer:*
Historically, individual controllers wrote their own SQL aggregation queries, causing numbers to diverge.
*IMS Architectural Fix:*
All dashboards route through a single, authoritative service class: `StudentAttendanceDirectoryService.java`.
- Whether a student views their profile, a mentor opens the roster, or an administrator generates an NBA report, they invoke the exact same method: `calculateAttendanceTotals(internshipId)`.
- Guarantees 100% mathematical consistency across the entire platform.

=== Q5.14: Can a student mark attendance for past dates or future dates?
*Answer:*
*Strictly No:*
- *Future Dates:* Blocked. Attendance can only be marked on or before the current local calendar date.
- *Past Dates:* Blocked by default. Previous dates are locked at 12:00 NOON.
- *Exception:* A student can only mark a past date if they have an active `late_attendance_permission` approved by their faculty mentor for that specific calendar date.

=== Q5.15: What database constraint prevents a student from submitting attendance twice on the same day?
*Answer:*
A unique compound database index on the `attendance_records` table:
`CREATE UNIQUE INDEX uq_internship_attendance_date ON attendance_records (internship_id, attendance_date);`
If a concurrent race condition bypasses application-level checks, PostgreSQL rejects the second write with a `UniqueViolationException` (Error code 23505), preserving data integrity.

---

== Category 6: Progress Reports & Internship Lifecycle (10 Questions)

=== Q6.1: What are the states in the Internship Lifecycle State Machine?
*Answer:*
1. `DRAFT`: Student created registration but has not submitted.
2. `PENDING_APPROVAL`: Submitted to III Cell Incharge for verification.
3. `APPROVED`: Officially approved by III Cell and assigned a faculty mentor.
4. `NOT_STARTED`: Approved, but current local date is before `start_date`.
5. `ONGOING`: Current local date is between `start_date` and `end_date` (inclusive).
6. `COMPLETED`: Current local date is strictly after `end_date`.
7. `TERMINATED`: Terminated prematurely due to disciplinary or administrative reasons.
8. `REJECTED`: Initial registration rejected by III Cell.

=== Q6.2: How is an internship determined to be completed? Does it require manual admin approval?
*Answer:*
*Date-Based Authoritative Lifecycle:*
- If an approved internship satisfies: $"Current Date" > "End Date"$, the system automatically evaluates its effective lifecycle status as `COMPLETED`.
- The `completion_date` automatically defaults to the registered `end_date`.
- Administrative review/sign-off by the III Cell Incharge is an independent compliance check and does *not* delay or block the date-based completion of the internship.

=== Q6.3: How does IMS calculate Weekly Report Period numbers for odd start dates?
*Answer:*
Many students start internships mid-week (e.g., Thursday, Nov 12).
*IMS Mathematical Formula:*
For any report covering date $D$:
$ "Elapsed Days" = D - "Start Date" $
$ "Report #" = ceil(("Elapsed Days" + 1) / 7) $
*Boundary Rules:*
- Week 1: Day 1 through Day 7.
- Week 2: Day 8 through Day 14.
- Report periods are strictly anchored to the individual internship's start date, eliminating alignment errors with calendar Sundays.

=== Q6.4: What is the difference between Weekly and Monthly Progress Reports?
*Answer:*
- *Weekly Report:* Focuses on immediate operational activities: daily bulleted task log, skills learned, blockers encountered, and total hours worked.
- *Monthly Report:* Comprehensive academic synthesis: executive summary of project milestones, software tools mastered, challenges solved, self-evaluation, and *mandatory uploaded photographs* of the student actively working at the company premises.

=== Q6.5: How does the Faculty Mentor evaluate a progress report?
*Answer:*
When a report is submitted, its status becomes `PENDING_REVIEW`:
1. Mentor inspects the report details, task logs, and uploaded photos in `/mentor/progress`.
2. Mentor inputs evaluation marks (e.g., $1-10$ rubric scale) and qualitative feedback comments.
3. Mentor clicks "Approve" (status becomes `APPROVED`) or "Request Revision" (status becomes `REVISION_REQUESTED` with feedback, allowing student re-submission).

=== Q6.6: Why were physical signatures removed from generated Report PDFs?
*Answer:*
In older workflows, PDFs contained empty signature lines requiring students to print, sign, scan, and re-upload documents.
*Modern Digital Compliance:*
Signatures were replaced with *Digital Tamper-Evident Audit Blocks*:
- The generated PDF dynamically includes:
  - Student Digital Submission Hash & Timestamp (`Submitted by John Doe on Nov 15, 2026 10:30 IST`).
  - Mentor Approval Stamp & Digital ID (`Approved by Prof. Sharma on Nov 16, 2026 14:15 IST`).
This eliminates paper waste, conforms to paperless university accreditation, and prevents forged ink signatures.

=== Q6.7: Can a student have two concurrent internships in IMS?
*Answer:*
*Policy Enforcement:*
- Under institutional rules, a student cannot hold two active, full-time `ONGOING` internships simultaneously.
- When submitting an internship registration, the backend checks for overlapping date ranges against existing `APPROVED` or `ONGOING` records for that student.
- If an overlap exists, registration is blocked unless flagged as a specialized part-time research fellowship approved by the Dean.

=== Q6.8: What happens when an internship is Terminated early?
*Answer:*
- Status is updated to `TERMINATED` with mandatory `termination_reason` and `termination_date`.
- Daily attendance submission is instantly blocked.
- Outstanding progress reports are locked.
- The student's attendance percentage is calculated up to the `termination_date`, and an institutional notice is dispatched.

=== Q6.9: How are site visit photographs stored and rendered?
*Answer:*
- Uploaded image files (JPEG, PNG) are validated for MIME type and file size ($<= 5$MB).
- Stored on disk in a secure, non-executable directory (`/uploads/reports/`) or cloud object storage.
- Filenames are randomized with UUIDs (`f47ac10b-58cc-4372-a567-0e02b2c3d479.jpg`) to prevent directory traversal and name collision attacks.
- Displayed in the Next.js frontend using optimized image components.

=== Q6.10: What is Soft Deletion, and why is it used for internships and reports?
*Answer:*
*Soft Deletion:* Instead of executing `DELETE FROM internships WHERE id = 5;`, the table includes `deleted_at TIMESTAMP NULL`.
- Deletion sets `deleted_at = NOW()`.
- Repository queries include `WHERE deleted_at IS NULL`.
*Why?* Academic and accreditation records must be preserved for 5–7 years for legal compliance and NBA auditing. Physical deletion destroys historical attendance data and audit trails.

---

== Category 7: AI Microservice, Resume Parsing & Fastify (10 Questions)

=== Q7.1: Why was Node.js / Fastify chosen for the AI Microservice instead of Python / Flask?
*Answer:*
1. *Fastify Performance:* Fastify is one of the fastest web frameworks in existence, capable of processing up to 75,000 requests/sec with minimal routing overhead and JSON schema compilation via `fast-json-stringify`.
2. *ONNX Runtime JavaScript (`@huggingface/transformers`):* Machine learning models converted to ONNX execute with native C++ SIMD hardware acceleration directly inside the Node.js V8 runtime.
3. *Single Language Synergy:* Using TypeScript/JavaScript across frontend and AI microservice simplifies code reuse and deployment containers.
4. *Memory Footprint:* Python PyTorch runtimes often consume $1.5 " GB"+$, whereas Fastify with ONNX operates within a lean $300 " MB"$ memory footprint.

=== Q7.2: What is Named Entity Recognition (NER)?
*Answer:*
NER is an Information Extraction subfield of Natural Language Processing (NLP). It automatically locates and classifies unstructured text elements into predefined categories.
In IMS, the model `oksomu/resume-ner` extracts entities such as:
- `SKILL` (e.g., Python, Docker, Spring Boot).
- `EXPERIENCE` (e.g., Software Intern, 6 months).
- `EDUCATION` (e.g., B.Tech Computer Science).
- `INSTITUTION` (e.g., IIT Delhi).

=== Q7.3: Explain how the Resume Parsing Pipeline processes a PDF.
*Answer:*
1. *Upload:* Student uploads resume PDF via `/api/resume/parse`.
2. *Text Extraction:* Fastify uses `pdf-parse` to extract raw textual strings from binary PDF streams.
3. *Tokenization:* Text is tokenized into word and sub-word tokens using the Hugging Face tokenizer.
4. *Transformer Inference:* The tokenized inputs pass through the ONNX-optimized transformer model.
5. *Entity Classification:* Softmax classification outputs token entity labels with confidence scores.
6. *Canonical Normalization:* Raw extracted strings are mapped to canonical industry skills (e.g., `"reactjs"`, `"react.js"` $->$ `"React"`).
7. *JSON Output:* Structured JSON returned to Spring Boot backend.

=== Q7.4: What are Vector Embeddings, and what model is used in IMS?
*Answer:*
- *Vector Embedding:* A high-dimensional numerical vector (array of floating-point numbers) that captures the semantic meaning and context of a text string.
- *Model:* `onnx-community/all-MiniLM-L6-v2-ONNX`.
- *Dimensions:* Maps any input sentence into a dense 384-dimensional vector space ($RR^384$). Words with similar conceptual meanings reside close to each other in this geometric space.

=== Q7.5: What is Cosine Similarity, and how does it match students to job opportunities?
*Answer:*
Cosine similarity measures the cosine of the angle between two non-zero vectors in multi-dimensional space:
$ "Cosine Sim"(A, B) = (A dot B) / (norm(A) norm(B)) = (sum A_i B_i) / (sqrt(sum A_i^2) sqrt(sum B_i^2)) $
*Application in IMS:*
- Vector $A$ represents the student's extracted skills and project summary.
- Vector $B$ represents the company's job opportunity requirements.
- The result is a normalized score between $-1$ and $+1$ (practically $0.0$ to $1.0$). A score of $0.85$ indicates an $85%$ semantic match, powering intelligent recommendations.

=== Q7.6: What is the deterministic Skill-Matching formula used in the Opportunities module?
*Answer:*
While vector embeddings provide semantic similarity, institutional placements also require strict deterministic skill overlap:
$ "Match %" = (|S inter R|) / (|R|) times 100 $
*Where:*
- $S$: Set of normalized skills possessed by the student.
- $R$: Set of mandatory skills required by the opportunity posting.
- $|S inter R|$: Cardinality (count) of skills present in both sets.
- *Example:* If a job requires `{Java, Spring Boot, PostgreSQL, Docker}` ($|R| = 4$) and the student has `{Java, Spring Boot, React, Git}` ($S inter R = {"Java", "Spring Boot"$, count 2), the match is $(2 / 4) times 100 = 50.0%$.

=== Q7.7: What is ONNX, and why is it beneficial?
*Answer:*
*ONNX (Open Neural Network Exchange):* An open standard format for representing machine learning models.
*Benefits:*
- Eliminates dependency on heavy Python ML frameworks (PyTorch, TensorFlow) in production.
- Enables execution across diverse runtimes (Node.js, C++, Java, browser WebAssembly).
- Built-in graph optimizations, constant folding, and hardware quantization (INT8/FP16) reduce memory usage and double inference speed.

=== Q7.8: How is PDF text extraction handled when a resume is an image scan?
*Answer:*
`pdf-parse` extracts text streams from selectable digital PDFs.
If a student uploads a flattened scanned image disguised as a PDF:
- The extracted text stream returns empty or below minimum character length ($< 50$ characters).
- The system catches this condition and prompts the student: *"Scanned or image-based PDF detected. Please upload a searchable digital PDF or enter your skills manually."*

=== Q7.9: How does the AI service handle concurrent inference requests?
*Answer:*
Node.js is single-threaded for JavaScript execution, but ONNX Runtime executes underlying tensor operations in a native C++ thread pool (`libuv` worker pool).
- Incoming HTTP requests are queued asynchronously.
- Tensor operations utilize multi-core CPU threads, preventing single requests from blocking the event loop.

=== Q7.10: What are canonical skills, and why is alias normalization necessary?
*Answer:*
Different resumes describe the same competency using different nomenclature:
- `"Node"`, `"Node.js"`, `"NodeJS"` $->$ Canonical: `"Node.js"`.
- `"Amazon Web Services"`, `"AWS Cloud"`, `"aws"` $->$ Canonical: `"AWS"`.
Without alias normalization, string matching fails to recognize that a student with `"NodeJS"` meets an opportunity requiring `"Node.js"`.

---

== Category 8: Database & PostgreSQL Internals (10 Questions)

=== Q8.1: What are Database Indexes, and how do B-Tree indexes work?
*Answer:*
*Database Index:* An auxiliary data structure that improves the speed of data retrieval operations on a database table at the cost of additional writes and storage space.
*B-Tree (Balanced Tree) Mechanics:*
- PostgreSQL's default index structure. It maintains sorted key values in a self-balancing hierarchical tree of pages.
- Search, insertion, and deletion operate in $O(log N)$ logarithmic time.
- Looking up a student by email across 100,000 records takes only 3 to 4 page reads, compared to a sequential full-table scan ($O(N)$) of thousands of disk blocks.

=== Q8.2: What is a Composite Index, and why is column order crucial?
*Answer:*
A composite index covers multiple columns, such as `idx_attendance_student_date (internship_id, attendance_date)`.
*Column Order Rule (Leftmost Prefix Rule):*
- The B-Tree is sorted first by the first column, then by the second.
- A query filtering by `WHERE internship_id = 5 AND attendance_date = '2026-11-15'` will use the index.
- A query filtering by `WHERE internship_id = 5` will also use the index.
- However, a query filtering *only* by `WHERE attendance_date = '2026-11-15'` *cannot* utilize this composite index efficiently because the tree is not partitioned by date at the top level!

=== Q8.3: Explain ACID properties with concrete IMS examples.
*Answer:*
- *Atomicity:* When submitting a report with photos, either the report record, the photo associations, and the audit log all save successfully, or *none* do. No partial records remain.
- *Consistency:* Database constraints (foreign keys, check constraints) are never violated. A report cannot reference a non-existent `internship_id`.
- *Isolation:* If two concurrent scheduled jobs attempt to mark automatic absences at 12:00 NOON, transaction isolation guarantees they do not corrupt each other's calculations.
- *Durability:* Once an attendance submission is committed, it is written to PostgreSQL's Write-Ahead Log (WAL) on disk. Even if the server suffers an immediate power failure, the record survives intact upon restart.

=== Q8.4: What are PostgreSQL Transaction Isolation Levels?
*Answer:*
1. *Read Uncommitted:* Dirty reads allowed (PostgreSQL treats this as Read Committed).
2. *Read Committed (PostgreSQL Default):* Queries only see data committed before the query began. Prevents dirty reads.
3. *Repeatable Read:* Queries see a snapshot of the database as of the start of the transaction. Prevents non-repeatable reads and phantom reads.
4. *Serializable:* Strict mathematical serializability. Transactions execute as if they ran sequentially one after the other. Prevents serialization anomalies at the cost of rollback retries.

=== Q8.5: What is Pessimistic vs Optimistic Locking?
*Answer:*
- *Optimistic Locking:* Assumes conflicts are rare. Tables include a `@Version int version` column. When saving, Hibernate checks `WHERE id = :id AND version = :oldVersion`. If another transaction updated the row first, an `OptimisticLockException` is thrown. Used in IMS for Report updates.
- *Pessimistic Locking:* Assumes conflicts are frequent. Locks the database row at the SQL level (`SELECT ... FOR UPDATE`). No other transaction can read or write that row until the locking transaction commits. Used in critical quota or seat-allocation processes.

=== Q8.6: What is Database Normalization, and is IMS in 3NF?
*Answer:*
Normalization organizes database tables to reduce data redundancy and eliminate update/delete anomalies:
- *1NF:* Atomic values; no repeating groups.
- *2NF:* In 1NF and all non-key attributes are fully functionally dependent on the entire primary key.
- *3NF:* In 2NF and no transitive dependencies exist (non-key attributes depend *only* on the primary key).
*IMS Compliance:* IMS is strictly normalized to 3NF. User data, company information, internships, attendance records, and evaluations reside in dedicated tables linked by primary/foreign keys.

=== Q8.7: What is the Write-Ahead Log (WAL) in PostgreSQL?
*Answer:*
The WAL is PostgreSQL's transaction log mechanism. Before any change is written to the actual database data pages on disk, a description of the change is written sequentially to the WAL.
*Purpose:*
- Ensures durability with high performance: sequential disk writes to the WAL are orders of magnitude faster than random disk writes across fragmented table files.
- Provides crash recovery: on unexpected reboot, PostgreSQL replays the WAL to restore data consistency.
- Enables streaming replication to secondary standby database servers.

=== Q8.8: How does PostgreSQL handle JSONB, and how does it differ from JSON?
*Answer:*
- `JSON`: Stored as raw text. Preserves exact whitespace and key ordering, but must be reparsed every time it is queried.
- `JSONB` (Binary JSON): Stored in a decomposed binary format. Minor overhead during insertion, but significantly faster query processing because no reparsing is needed. Supports GIN (Generalized Inverted Index) indexing for instantaneous key-value searches.

=== Q8.9: What is Connection Pooling, and why is HikariCP the default in Spring Boot?
*Answer:*
Establishing a physical TCP connection to PostgreSQL is expensive (handshake, SSL negotiation, authentication, process spawning).
- *Connection Pool:* Maintains a pool of pre-allocated, active database connections ready for immediate reuse.
- *HikariCP:* A high-performance JDBC connection pool known for zero-overhead byte-code engineering, lock-free micro-optimizations, and exceptional concurrency throughput.

=== Q8.10: What is a Database Deadlock, and how does PostgreSQL detect it?
*Answer:*
*Deadlock:* A situation where Transaction A holds Lock 1 and waits for Lock 2, while Transaction B holds Lock 2 and waits for Lock 1. Neither can proceed.
*Detection:*
PostgreSQL runs a background deadlock detection algorithm. If a cyclic wait-for dependency persists beyond `deadlock_timeout` (default 1 second), PostgreSQL breaks the cycle by aborting one of the transactions with a `40P01` error (`deadlock_detected`), allowing the other transaction to proceed.

---

== Category 9: System Design, Scalability & Reliability (10 Questions)

=== Q9.1: How would you scale IMS to handle 100,000 concurrent students marking attendance at 09:00 AM?
*Answer:*
A sudden spike at 09:00 AM (thundering herd) requires horizontal scaling and asynchronous decoupling:
1. *Stateless Backend Horizontal Scaling:* Deploy multiple Spring Boot instances behind an AWS ALB (Application Load Balancer) or Nginx reverse proxy.
2. *Asynchronous Message Queuing (Apache Kafka / RabbitMQ):* Instead of executing synchronous database writes for GPS/AI calculations during the HTTP request:
   - The API pushes attendance submissions into a high-throughput Kafka topic (`attendance-submissions`).
   - Responds to the student immediately with `202 Accepted` ("Attendance queued for verification").
   - A cluster of worker consumer services reads from Kafka, performs Haversine and EXIF math, and writes to PostgreSQL at a controlled rate.
3. *Database Read/Write Splitting:* Route all read queries (dashboards, rosters) to PostgreSQL Read Replicas, leaving the Primary database dedicated exclusively to write traffic.
4. *Redis Distributed Caching:* Cache static internship details, student profiles, and mentor allocations in Redis with a 1-hour TTL.

=== Q9.2: How would you implement rate limiting to prevent Denial of Service (DoS)?
*Answer:*
Implement the *Token Bucket Algorithm* using Redis:
- Each user or IP is assigned a bucket of tokens (e.g., maximum 60 tokens, refilling at 1 token/second).
- Every incoming API request consumes 1 token. If the bucket is empty, return `429 Too Many Requests`.
- In Spring Boot, this is achieved using Bucket4j or at the API Gateway level (Nginx / Cloudflare).

=== Q9.3: What is the difference between horizontal and vertical scaling?
*Answer:*
- *Vertical Scaling (Scale-Up):* Adding more power (CPU cores, RAM, faster NVMe SSD) to a single machine. Limitation: finite hardware ceiling, expensive, single point of failure.
- *Horizontal Scaling (Scale-Out):* Adding more machines/nodes to the pool (e.g., running 10 small containers instead of 1 giant server). Provides fault tolerance, dynamic auto-scaling, and virtually unlimited capacity.

=== Q9.4: How would you secure sensitive student PII (Personally Identifiable Information)?
*Answer:*
1. *Encryption at Rest:* PostgreSQL database files encrypted using AES-256 (TDE or LUKS disk encryption).
2. *Encryption in Transit:* Strict TLS 1.3 for all HTTP connections with HSTS (HTTP Strict Transport Security).
3. *Application-Level Field Encryption:* Storing sensitive national IDs or phone numbers using Spring Data JPA Attribute Converters with AES-GCM.
4. *Data Masking:* Masking student email and phone numbers in administrative logs and audit trails (`j**e@college.edu`).

=== Q9.5: What is the Circuit Breaker pattern, and where should it be applied in IMS?
*Answer:*
*Circuit Breaker Pattern:* Prevents cascading failures when a downstream dependency (e.g., the AI Microservice) is failing or slow:
- *Closed State:* Requests pass through normally.
- *Open State:* If failure rate exceeds a threshold (e.g., 50% over 10 seconds), the circuit opens. Subsequent requests fail immediately or return a fallback response without calling the broken service.
- *Half-Open State:* Periodically allows a trial request through. If it succeeds, the circuit closes; if it fails, it remains open.
- In Spring Boot, implemented using *Resilience4j* on the HTTP client calling the AI service.

=== Q9.6: How would you handle file storage for 500,000 student report photographs?
*Answer:*
Storing large binary files directly inside PostgreSQL (`BYTEA`) causes database bloat and slow backups.
*Production Solution:*
1. Use an S3-compatible Cloud Object Store (Amazon S3, Google Cloud Storage, or MinIO).
2. The client requests a *Presigned Upload URL* from the backend.
3. The client uploads the binary image directly to S3 via HTTPS PUT, completely bypassing the backend application servers.
4. The backend only persists the lightweight immutable S3 object URL (`https://bucket.s3.amazonaws.com/...`) in PostgreSQL.

=== Q9.7: What is database sharding, and would IMS ever need it?
*Answer:*
*Sharding:* Horizontally partitioning a database table across multiple independent physical database servers based on a shard key (e.g., `institution_id`).
*Necessity in IMS:*
For a single university or a consortium of 50 colleges ($< 1,000,000$ records), PostgreSQL with table partitioning (by academic year) and proper indexing handles the load with sub-millisecond query times. Sharding introduces massive architectural complexity (distributed transactions, cross-shard joins) and is only justified for multi-tenant SaaS platforms scaling to tens of millions of users.

=== Q9.8: How do you guarantee idempotency in payment or attendance APIs?
*Answer:*
*Idempotence:* The property of an operation where making multiple identical requests has the same effect as making a single request.
*Implementation:*
1. The client generates a unique UUID `Idempotency-Key` and sends it in the HTTP header.
2. The backend records the key in Redis or a DB table with a status `PROCESSING`.
3. If a duplicate request arrives with the same key, the backend returns the cached initial response instead of executing the business logic a second time.

=== Q9.9: What monitoring and observability tools would you integrate in production?
*Answer:*
1. *Metrics:* Prometheus scraping Spring Boot Actuator `/actuator/prometheus` endpoints (JVM memory, GC pauses, HTTP request duration, connection pool active threads).
2. *Visualization:* Grafana dashboards.
3. *Log Aggregation:* ELK Stack (Elasticsearch, Logstash, Kibana) or Grafana Loki.
4. *Distributed Tracing:* OpenTelemetry / Jaeger for tracking end-to-end request latency across Next.js, Spring Boot, and the AI sidecar.

=== Q9.10: How would you perform zero-downtime deployments for IMS?
*Answer:*
Using *Blue-Green Deployment* or *Rolling Updates* on Kubernetes:
1. Version 1 (Blue) is actively serving traffic.
2. Version 2 (Green) is deployed and health checks pass.
3. Reverse proxy / load balancer switches traffic seamlessly to Green.
4. *Database Migrations:* Flyway scripts must follow the *Expand and Contract Pattern* (only backward-compatible additive changes like new columns; never renaming or dropping columns until all running versions have transitioned).

---

== Category 10: Testing, Debugging & Troubleshooting (10 Questions)

=== Q10.1: What is the difference between Unit Testing and Integration Testing?
*Answer:*
- *Unit Testing:* Tests an isolated unit of code (a single method or class) in total isolation from external systems. All dependencies are mocked using Mockito (`@Mock`, `@InjectMocks`). Fast, executes in milliseconds.
- *Integration Testing:* Tests the interaction between multiple layers of the application (e.g., Controller $->$ Service $->$ Repository $->$ Database). In Spring Boot, annotated with `@SpringBootTest` or `@DataJpaTest`, running against real database containers via Testcontainers.

=== Q10.2: Why use Testcontainers instead of an H2 in-memory database for testing?
*Answer:*
*The Problem with H2:* H2 is not PostgreSQL! H2 does not support native PostgreSQL syntax, `TIMESTAMPTZ` nuances, composite unique constraints with nulls, advanced JSONB operators, or specific locking semantics. Code passing on H2 can silently fail in production on PostgreSQL!
*Testcontainers:* Spins up a real, ephemeral PostgreSQL Docker container during the test suite execution. Guarantees 100% production parity.

=== Q10.3: How do you debug a `NullPointerException` (NPE) in Spring Boot?
*Answer:*
1. Inspect the stack trace for line numbers. In Java 17, Helpful NullPointerExceptions precisely identify which variable was null (`Cannot invoke "String.length()" because "user.getName()" is null`).
2. Verify dependency injection: ensure the field was not left uninitialized or missed by constructor injection.
3. Use Java `Optional<T>` for methods that may return no result, forcing explicit null handling.

=== Q10.4: How did you fix the Spring Boot startup failure caused by `BeanInstantiationException`?
*Answer:*
*Root Cause:* In `AttendanceSubmissionService.java`, a custom parameterized constructor was introduced, but another dependency injected into it lacked a matching Spring Bean or `@Autowired` was missing, causing Spring's reflection mechanism to search for an absent no-argument default constructor.
*Fix:* Consolidated constructor injection using Lombok `@RequiredArgsConstructor` on the class and ensuring every injected dependency (including newly created schedule and exception repositories) was properly annotated with `@Service` or `@Repository` for IoC container registration.

=== Q10.5: How do you troubleshoot high CPU usage in a running Spring Boot application?
*Answer:*
1. Capture thread dumps using `jcmd <PID> Thread.print` or `jstack`.
2. Identify threads in `RUNNABLE` state consuming CPU time.
3. Correlate thread IDs with top CPU threads from Linux command `top -H -p <PID>`.
4. Inspect the offending method in code (often an unintentional infinite loop, regex catastrophic backtracking, or heavy unindexed database sorting).

=== Q10.6: How do you identify and fix a memory leak in Java?
*Answer:*
1. Monitor heap growth using VisualVM, JConsole, or Eclipse Memory Analyzer (MAT).
2. Trigger a heap dump: `jcmd <PID> GC.heap_dump /tmp/dump.hprof`.
3. Analyze dominator trees to identify objects retaining the largest shallow/retained heap memory.
4. Common causes in web apps: static collections holding references to user sessions, unclosed I/O streams, or thread-local variables not cleaned up after request processing.

=== Q10.7: How do you test client-side React components?
*Answer:*
Using *Jest* and *React Testing Library*:
- Focuses on user-centric behavior rather than implementation details.
- Simulates user interactions: `fireEvent.click(button)`, `userEvent.type(input, 'test')`.
- Asserts DOM presence: `expect(screen.getByText('Attendance Marked')).toBeInTheDocument()`.

=== Q10.8: What is Mockito and how does `@MockBean` work in Spring Boot?
*Answer:*
- *Mockito:* A Java mocking framework used to create dummy objects that return predetermined values (`when(repo.findById(1L)).thenReturn(Optional.of(mockUser))`).
- `@MockBean`: A Spring Boot test annotation that replaces an existing bean inside the `ApplicationContext` with a Mockito mock, allowing developers to isolate controllers from actual database repositories during `@WebMvcTest`.

=== Q10.9: What is Code Coverage, and is 100% coverage necessary?
*Answer:*
*Code Coverage:* A metric indicating the percentage of lines, branches, or instructions executed during automated test runs (measured via JaCoCo).
*Perspective:* 100% coverage is often a vanity metric that tests trivial getters/setters without verifying business edge cases. A solid 80–85% branch coverage focusing on critical business logic (attendance calculations, report submissions, security filters) is vastly superior to shallow 100% line coverage.

=== Q10.10: How do you troubleshoot slow SQL queries in PostgreSQL?
*Answer:*
1. Run `EXPLAIN ANALYZE <SQL Query>` in `psql`.
2. Inspect the query execution plan:
   - `Seq Scan` (Sequential Scan): Indicates the database is reading the entire table from disk because an index is missing or ignored.
   - `Index Scan` / `Index Only Scan`: Indicates optimal B-Tree lookup.
3. Enable `pg_stat_statements` to track the most time-consuming queries across the entire database.

---

== Category 11: Edge AI, MediaPipe & Computer Vision (10 Questions)

=== Q11.1: What is Google MediaPipe Vision, and how does it operate in the browser?
*Answer:*
MediaPipe is Google's open-source cross-platform machine learning framework for live perceptual computing.
In the browser, MediaPipe Vision compiles lightweight neural network graphs into *WebAssembly (WASM)* binaries with WebGL/WebGPU acceleration. This enables high-frame-rate ($30+ " FPS"$) facial landmark tracking directly on the client's device without sending video frames over the internet.

=== Q11.2: Why perform Edge AI face tracking on the client rather than the server?
*Answer:*
1. *Zero Server Video Ingestion Overhead:* Streaming HD video feeds from thousands of students to a central server would require massive bandwidth, expensive GPU clusters, and high infrastructure costs.
2. *Absolute Privacy Protection:* Biometric facial video streams never leave the student's personal device; only a tiny cryptographic verification proof token is transmitted upon verified blink.
3. *Zero Latency:* Client-side inference provides instantaneous visual feedback to the student with no network round-trip delay.

=== Q11.3: How many facial landmarks does MediaPipe Face Mesh track?
*Answer:*
MediaPipe Face Mesh tracks *468 3D facial landmarks* (or 478 including iris tracking landmarks) in real time. Each landmark point has $(X, Y, Z)$ spatial coordinates normalized between $0.0$ and $1.0$ relative to image dimensions.

=== Q11.4: Explain how Liveness Detection defeats photo presentation attacks.
*Answer:*
*Presentation Attack (Spoofing):* An imposter holds up a printed photograph or smartphone screen showing the student's face in front of the camera.
*Liveness Defeat Mechanism:*
- A static photo has an immutable Eye Aspect Ratio ($"EAR" = "constant"$).
- MediaPipe continuously samples EAR across successive video frames.
- A live human must dynamically blink: EAR must drop sharply below $0.20$ and rebound to $> 0.25$ within a natural physiological duration ($100-400 " ms"$).
- Static photos and non-responsive images fail this temporal threshold test.

=== Q11.5: What happens if a student's webcam lighting is very dim?
*Answer:*
Under poor lighting, landmark confidence scores drop. MediaPipe provides a detection confidence metric. If confidence falls below $0.5$, the client displays an alert: *"Face not detected clearly. Please move to a well-lit area."* The capture button remains disabled until confident facial alignment is established.

=== Q11.6: How is WebAssembly (WASM) initialized in a Next.js application?
*Answer:*
WASM files (`.wasm`) and model weight assets (`.task` or `.tflite`) are served as static binary assets from Next.js `public/` directory.
During component initialization, `@mediapipe/tasks-vision` loads the WASM runtime into memory asynchronously using `FilesetResolver.forVisionTasks()`, caching the binary in the browser for subsequent visits.

=== Q11.7: What are the landmark indices for the left and right eyes in MediaPipe?
*Answer:*
- *Left Eye Landmarks:* Upper and lower eyelid bounds include indices 362, 385, 387, 263, 373, 380.
- *Right Eye Landmarks:* Upper and lower eyelid bounds include indices 33, 160, 158, 133, 153, 144.
The EAR is calculated independently for both eyes and averaged to prevent single-eye winking fraud.

=== Q11.8: Can a student bypass Edge AI by modifying the client-side JavaScript?
*Answer:*
*Defense-in-Depth:* While client-side JavaScript can theoretically be tampered with in browser developer tools:
1. Client code is minified, bundled, and obfuscated.
2. The client must still submit the captured photo to the backend.
3. The backend independently validates EXIF metadata, GPS coordinates, and server-side submission timestamps.
4. Faculty mentors visually review attendance logs and progress report photographs, making persistent spoofing easily detectable.

=== Q11.9: What is the computational cost of running MediaPipe on a low-end mobile phone?
*Answer:*
MediaPipe models use Depthwise Separable Convolutions and quantized INT8 weights. On an average budget smartphone, inference consumes $< 15%$ CPU and $< 40 " MB"$ RAM, maintaining a smooth $25-30 " FPS"$ pipeline.

=== Q11.10: Why is WebGL / WebGPU acceleration important for Edge AI?
*Answer:*
CPUs are optimized for complex sequential instruction execution. Neural networks, however, require massive parallel matrix multiplications. WebGL exposes the device's Graphics Processing Unit (GPU) through the browser, allowing MediaPipe to parallelize tensor calculations across hundreds of GPU shader cores.

---

== Category 12: Scenario-Based & Real-World Edge Cases (10 Questions)

=== Q12.1: Scenario: A student's phone has no internet while at the office. They return to their hostel at 02:00 PM and try to mark attendance. What happens?
*Answer:*
- At 02:00 PM, the 12:00 NOON submission window has already closed.
- Furthermore, the student's GPS location is now at the hostel (miles away from the registered workplace, failing the 200m Haversine check).
- The submission is rejected.
- *Remedy:* The student must contact their faculty mentor and submit a *Late Attendance Permission Request* detailing the network outage. If approved, the mentor grants a one-time exemption allowing the student to mark attendance for that date.

=== Q12.2: Scenario: A company moves its office to a new building 5 km away mid-internship. How does IMS handle this?
*Answer:*
- The student's attendance would immediately fail the Haversine 200m radius check against the old coordinates.
- *Procedure:*
  1. In Student Dashboard, the student navigates to Internship Details and clicks "Request Workplace Location Update".
  2. The student pins the new office location on the Leaflet map.
  3. The status of the workplace geofence reverts to `PENDING_MENTOR_APPROVAL`.
  4. The faculty mentor receives an automated notification, verifies the company's address change, and clicks "Approve".
  5. The new coordinates become active, and future check-ins succeed.

=== Q12.3: Scenario: Two students are interning at the exact same company. Can they mark attendance for each other?
*Answer:*
*No:*
1. Each student must log in using their own unique credentials protected by BCrypt and individual JWTs.
2. Edge AI requires live facial landmark detection matching the student's profile.
3. Simultaneous submissions from the same IP or device session are flagged in audit logs.

=== Q12.4: Scenario: An intern works on a national holiday (e.g., Independence Day). How is this recorded?
*Answer:*
- By default, national holidays are registered as `COMPANY_HOLIDAY` exceptions.
- If the company explicitly requires the student to work for an emergency release, the student or mentor registers an `EXTRA_WORKDAY` exception for that specific date.
- The date is converted to an expected working day, allowing the student to mark attendance and earn credit.

=== Q12.5: Scenario: A student submits a Weekly Progress Report for Week 3 before submitting Week 1. Is this allowed?
*Answer:*
- The system enforces sequential compliance: progress reports must be submitted in chronological sequence.
- Attempting to submit Week 3 while Week 1 or Week 2 remains unsubmitted triggers a validation error: *"Previous reporting periods must be completed before submitting subsequent weeks."*

=== Q12.6: Scenario: A student claims they were present, but the dashboard shows ABSENT. How does the mentor investigate?
*Answer:*
The mentor opens the *Student Attendance Audit Trail*:
1. Inspects the `attendance_records` table: did a submission occur?
2. If status is `ABSENT` with source `SYSTEM_AUTOMATIC`, no submission was recorded before 12:00 NOON.
3. If an attempt was rejected, the audit log shows the exact failure reason (e.g., `GPS_DISTANCE_EXCEEDED: 450m` or `ACCURACY_TOO_POOR: 320m`).
4. If a genuine glitch occurred, the mentor uses administrative override to correct the status to `PRESENT`.

=== Q12.7: Scenario: A student's registered internship ends on Friday, but they submit a report on Sunday. Does the system allow it?
*Answer:*
*Yes:* Report submission deadlines typically allow a grace period (e.g., 5 days following the conclusion of a reporting cycle). However, the student *cannot* mark daily attendance for Saturday or Sunday because the internship's authoritative date lifecycle marked it `COMPLETED` on Friday.

=== Q12.8: Scenario: The database server runs out of disk space during peak morning submissions. What happens?
*Answer:*
- PostgreSQL enters read-only emergency mode to protect WAL consistency; incoming writes fail.
- Spring Boot's `@Transactional` boundaries catch the database exception and roll back all active transactions, preventing partial data corruption.
- Spring Boot returns `503 Service Unavailable` with friendly messages.
- *Recovery:* Administrators expand storage volume; PostgreSQL resumes normal operation; students are granted a 2-hour late submission window.

=== Q12.9: Scenario: A student attempts to upload a 50MB RAW image file for report verification. How is it handled?
*Answer:*
1. *Frontend Validation:* Client-side file input checks `file.size <= 5 * 1024 * 1024` and MIME type (`image/jpeg`, `image/png`). Rejects the upload immediately before network transmission.
2. *Backend Defense:* Spring Boot's `spring.servlet.multipart.max-file-size=5MB` rejects oversized payloads with `MaxUploadSizeExceededException` (HTTP 413 Payload Too Large).

=== Q12.10: Scenario: A faculty mentor leaves the institution mid-semester. How are their assigned students managed?
*Answer:*
- The III Cell Incharge opens `/admin/mentors`.
- Selects the departing mentor and clicks "Reallocate Students".
- Selects the replacement faculty mentor.
- The backend executes a bulk update: `UPDATE internships SET mentor_id = :newMentorId WHERE mentor_id = :oldMentorId AND status = 'ONGOING'`.
- All historical reports and attendance remain completely intact, and the new mentor instantly gains review privileges.

---

== Category 13: Accreditation, Compliance & Institutional Impact (10 Questions)

=== Q13.1: How does IMS directly support NBA (National Board of Accreditation) Tier-I / Tier-II criteria?
*Answer:*
NBA Accreditation evaluates outcome-based education (OBE):
- *Criterion 4 (Students' Performance):* Requires documented industrial training and internships.
- *Criterion 7 (Industry-Institute Interaction):* Evaluates the structure and rigor of internship monitoring.
- IMS provides:
  1. Direct mapping of internship tasks to Program Outcomes (POs) and Program Specific Outcomes (PSOs).
  2. Objective, verifiable attendance records that prove real industrial presence.
  3. Continuous evaluation rubrics from faculty mentors and industry supervisors.
  4. Instant generation of standardized compliance audit dossiers.

=== Q13.2: What are Program Outcomes (POs), and how does an internship satisfy them?
*Answer:*
POs are statements that describe what students are expected to know and be able to do by graduation (prescribed by the Washington Accord):
- *PO1 (Engineering Knowledge):* Applying theoretical computer science principles to production codebases.
- *PO5 (Modern Tool Usage):* Learning enterprise tools (Docker, Git, Spring Boot, Next.js).
- *PO8 (Ethics):* Maintaining professional work ethics, punctual attendance, and intellectual property confidentiality.
- *PO9 (Individual and Team Work):* Collaborating with industry professionals in multidisciplinary teams.
- *PO10 (Communication):* Authoring weekly technical progress reports and final project presentations.

=== Q13.3: How does IMS support NAAC (National Assessment and Accreditation Council) audits?
*Answer:*
NAAC Criterion 1.3 (Curriculum Enrichment) and Criterion 3.5 (Collaborations):
- Requires statistical proof of experiential learning through internships.
- IMS provides instantaneous one-click exports of quantitative institutional metrics: total students placed, gender ratios, industry domain distributions, and completion percentages.

=== Q13.4: Why is tamper-evident logging required for institutional records?
*Answer:*
Institutional accreditation bodies inspect records to verify that institutions do not award grades or attendance retroactively. Immutable audit logging (recording exact timestamps, IP addresses, and user roles for every status change) guarantees that student evaluations represent authentic, timely academic tracking.

=== Q13.5: How does the Continuous Internal Evaluation (CIE) rubric function in IMS?
*Answer:*
Instead of assigning an arbitrary final grade at the end of the semester:
- Mentors grade 8 to 12 Weekly Reports (weight: 40%).
- Mentors grade 2 to 3 Monthly Synthesis Reports (weight: 30%).
- Attendance percentage contributes to professional punctuality (weight: 15%).
- Final Industry Supervisor Feedback contributes to industrial performance (weight: 15%).
- IMS aggregates these weighted scores automatically into the final institutional CIE grade.

=== Q13.6: What is AICTE's mandate regarding undergraduate engineering internships?
*Answer:*
AICTE mandates a minimum of *14 to 20 credits* of internship/entrepreneurial activities for undergraduate engineering students (equivalent to 6 to 8 weeks of full-time internship). IMS ensures that every graduating student fulfills the requisite number of certified working days.

=== Q13.7: How does IMS handle student feedback on industry companies?
*Answer:*
At the conclusion of an internship, students complete an exit survey evaluating the company: work culture, mentorship quality, relevance of technical tasks, and stipend fairness. This data helps the III Cell identify premier hiring partners and blacklist exploitative organizations.

=== Q13.8: How are exported PDF dossiers formatted to satisfy academic inspection teams?
*Answer:*
Generated dossiers include:
- Official university emblem and department header.
- Student registration, USN/Roll Number, and batch year.
- Company registration certificate number and workplace address.
- Day-by-day attendance log with verification source.
- Complete weekly task logs, mentor rubrics, and site photographs.
- Digital audit timestamps and college seal placeholder.

=== Q13.9: How does IMS promote green campus initiatives?
*Answer:*
A single cohort of 500 students submitting 12 weekly reports and 3 monthly reports over a semester consumes over *30,000 sheets of paper* (approx. 3 trees) in manual logbooks. IMS digitizes the entire lifecycle end-to-end, achieving a 100% paperless operation.

=== Q13.10: How does the system ensure equity for students with physical disabilities or remote work assignments?
*Answer:*
For certified remote/work-from-home (WFH) internships approved by the III Cell:
- The system allows the workplace geofence to be registered at the student's residential address, or configures the internship with `GEOFENCE_EXEMPT` mode.
- Attendance is validated via Edge AI facial liveness and periodic task submissions without enforcing commercial office GPS boundaries.

---

== Category 14: Personal Contribution & Engineering Depth (10 Questions)

=== Q14.1: What was your specific individual contribution to this project?
*Answer:*
I designed and implemented the full-stack architecture end-to-end:
1. Engineered the relational schema across 60 Flyway migrations in PostgreSQL.
2. Developed the complete Spring Boot 3.4.5 backend services, including stateless JWT security, Haversine GPS validation, EXIF metadata extraction, and PDFBox document generation.
3. Built the Next.js 16 frontend with interactive Leaflet geofencing, MediaPipe WebAssembly face mesh liveness, and responsive Tailwind layouts.
4. Architected and deployed the Node.js Fastify AI sidecar microservice running ONNX Hugging Face transformer models for automated resume parsing and semantic skill matching.
5. Diagnosed and resolved complex distributed bugs, including cross-dashboard attendance reconciliation and UTC timezone drift.

=== Q14.2: What was the most difficult bug you encountered, and how did you resolve it?
*Answer:*
*The Cross-Dashboard Attendance Inconsistency Bug:*
Students who attended multiple days showed conflicting attendance totals across the Student, Mentor, and Admin dashboards (e.g., Student dashboard showed 38 days, Mentor showed 2 present and 36 absent).
*Diagnosis:*
Three separate SQL aggregation queries had evolved independently in different controllers. One query failed to filter by `internship_id` (aggregating old internships), another treated unapproved late submissions as absences, and a third suffered from UTC date shift.
*Resolution:*
I centralized all attendance aggregation logic into one authoritative service: `StudentAttendanceDirectoryService.java`. I unified the mathematical formulas, enforced Asia/Kolkata timezone normalization, and updated all dashboards to query this single source of truth.

=== Q14.3: If you were given another 6 months to work on this project, what major feature would you build?
*Answer:*
I would build an *Autonomous Real-Time Anomaly Detection Engine*:
- Using unsupervised machine learning (Isolation Forests or Autoencoders) to analyze student check-in telemetry patterns.
- Detecting subtle behavioral anomalies: identical check-in times across groups of students, anomalous accelerometer/gyroscope movement during photo capture, or sudden network IP hopping.
- In addition, I would develop native iOS and Android applications using React Native with hardware-backed biometric Secure Enclave integration.

=== Q14.4: How did you ensure your code is clean, maintainable, and adheres to SOLID principles?
*Answer:*
- *Single Responsibility Principle (SRP):* Separated controllers (HTTP handling), services (business logic), repositories (data access), and specialized helpers (Haversine calculator, EXIF extractor).
- *Open/Closed Principle (OCP):* Used strategy interfaces for attendance verification, allowing new verification modes to be added without modifying existing submission code.
- *Liskov Substitution Principle (LSP):* Derived repository interfaces seamlessly substitute Spring Data `JpaRepository`.
- *Interface Segregation Principle (ISP):* Kept DTOs and API interfaces focused and lean.
- *Dependency Inversion Principle (DIP):* High-level services depend on repository abstractions rather than concrete database drivers.

=== Q14.5: What coding standards and linters were used in the project?
*Answer:*
- *Frontend:* ESLint with Next.js Core Web Vitals config and Prettier for automated code formatting. Strict TypeScript compilation (`noImplicitAny: true`).
- *Backend:* Checkstyle enforcing Google Java Style Guide conventions, Lombok for boilerplate elimination, and SpotBugs for static bytecode defect analysis.

=== Q14.6: How did you handle configuration management across development and production environments?
*Answer:*
Using Spring Profiles (`application-dev.properties` and `application-prod.properties`):
- Dev profile: connects to local PostgreSQL container, enables detailed SQL query logging (`show-sql: true`), and uses permissive CORS.
- Prod profile: reads credentials exclusively from secure environment variables, disables SQL logging, enforces HTTPS HSTS, and uses production database connection pool sizing.

=== Q14.7: What browser APIs did you explore that didn't make it into the final build?
*Answer:*
We experimented with the *Web Bluetooth API* to detect institutional BLE (Bluetooth Low Energy) beacons placed at company entrances. While highly effective, it was shelved because many student laptops and budget smartphones lack compatible Bluetooth hardware or restrict Web Bluetooth access inside browser sandboxes. We pivoted to GPS + Edge AI liveness, which is universally accessible.

=== Q14.8: How did you verify that the mathematical calculations (Haversine, EAR, Attendance %) are correct?
*Answer:*
Via comprehensive automated JUnit 5 unit tests with parameterized test datasets:
- Fed verified global coordinate pairs (e.g., distance between London and Paris) into the Haversine calculator, asserting results within $0.01%$ of standard geodetic tables.
- Fed synthetic eye aspect coordinate arrays into the EAR calculator to assert exact threshold triggers ($0.18 -> "blink"$, $0.32 -> "open"$).
- Tested attendance edge cases (0 working days, 100% holidays, leap years, odd start dates) to prevent division-by-zero crashes.

=== Q14.9: What was the biggest trade-off you had to make during system design?
*Answer:*
*The AI Model Deployment Trade-Off:*
We had to choose between running a state-of-the-art 7-billion-parameter LLM (like Llama 3 or Mistral) via an external API vs running a compact 384-dimensional ONNX transformer model locally.
- Large LLM: Richer parsing, but high API cost, latency ($3-5$ seconds), and dependency on external cloud services.
- Local ONNX: Faster ($< 200 " ms"$), completely free, runs offline, zero data privacy leakage to third-party APIs.
- *Decision:* We prioritized data privacy, zero operating cost, and sub-second response times by selecting the local ONNX transformer pipeline.

=== Q14.10: Why should the external examiner award this project an 'A' grade?
*Answer:*
Because IMS is not a trivial CRUD prototype; it is an enterprise-grade, production-hardened institutional platform:
1. Solves a high-stakes, real-world educational problem directly impacting NBA accreditation.
2. Employs advanced engineering: WebAssembly Edge AI, mathematical geofencing, ONNX NLP sidecars, and stateless JWT security with instant invalidation.
3. Exhibits exceptional data integrity: 60 versioned Flyway migrations, ACID compliance, zero N+1 queries, and unified cross-dashboard mathematics.
4. Backed by rigorous automated test suites and complete technical documentation.

---

== Category 15: Rapid-Fire Technical Terminology (15 Questions)

#table(
  columns: (1fr, 3fr),
  fill: (col, row) => if row == 0 { rgb("#1e293b") } else if calc.even(row) { rgb("#f8fafc") } else { white },
  stroke: (col, row) => if row == 0 { none } else { 0.5pt + rgb("#cbd5e1") },
  inset: 7pt,
  table.header(
    [*Technical Term*], [*One-Sentence Precision Definition*]
  ),
  [*JWT*], [An open standard (RFC 7519) defining a compact, URL-safe container for cryptographically transmitting verified claims between parties as a JSON object.],
  [*Haversine Formula*], [An essential spherical trigonometry equation calculating great-circle surface distances between two coordinate points on a sphere given their latitudes and longitudes.],
  [*Edge AI*], [Executing machine learning inference algorithms locally on client-side hardware devices rather than offloading computation to centralized cloud servers.],
  [*Flyway*], [An open-source database migration tool that applies sequential, version-controlled SQL scripts to guarantee consistent schema evolution across environments.],
  [*BCrypt*], [A password-hashing function based on the Blowfish cipher incorporating a cryptographic salt and configurable work factor to protect against brute-force attacks.],
  [*Entity Graph*], [A JPA 2.1 specification feature allowing developers to define which entity relationships should be fetched eagerly in a single SQL query, defeating the N+1 problem.],
  [*Pessimistic Locking*], [A concurrency control mechanism that places an exclusive row-level database lock (`SELECT FOR UPDATE`) on accessed data to prevent concurrent modifications.],
  [*WebAssembly (WASM)*], [A low-level binary code format that executes with near-native hardware performance inside modern web browsers alongside JavaScript.],
  [*MediaPipe*], [Google's cross-platform framework for building modular, high-performance machine learning pipelines for live perceptual data like faces and poses.],
  [*ONNX*], [Open Neural Network Exchange: an open standard format representing machine learning models to enable cross-framework and cross-platform hardware acceleration.],
  [*Fastify*], [A highly performant, low-overhead Node.js web framework focused on minimal routing latency and automatic JSON schema compilation.],
  [*Idempotency*], [The property of an API operation where making multiple identical requests produces the exact same system state and outcome as a single request.],
  [*Tailwind CSS*], [A utility-first CSS framework providing low-level styling classes that compose directly inside markup to construct custom responsive user interfaces.],
  [*Next.js App Router*], [A modern React framework architecture utilizing React Server Components, nested streaming layouts, and file-based routing.],
  [*HikariCP*], [A high-performance, lightweight JDBC connection pool engineered with lock-free micro-optimizations for minimal resource consumption and high concurrency.]
)
"""
