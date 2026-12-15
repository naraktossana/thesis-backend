# Code Quality Rules

Rules every pull request must follow. Reviewers use the checklist at the bottom.
The goal is code that is **correct, readable and consistent** — so anyone on the team can
pick up anyone else's work.

---

## 1. Git & pull requests

| Rule | Why |
|---|---|
| Never push to `main` or `dev` — always a branch + PR | Every change gets a second pair of eyes |
| Branch names: `feature/<name>`, `fix/<name>`, `docs/<name>`, `ci/<name>` | You can tell what a branch does at a glance |
| One PR = one feature or fix | Small PRs get reviewed properly; big ones get rubber-stamped |
| Aim for **under ~400 changed lines** per PR | Beyond that, reviewers stop reading carefully |
| PR title says what it does: `Add user registration endpoint` | The title becomes the history of the project |
| PR description: **what** changed, **why**, and **how to test** it | The reviewer should not have to guess |
| `./gradlew build` passes locally **before** opening the PR | Don't make reviewers find compile errors |
| Resolve every review comment before merging | Unanswered comments are unfinished work |

**Commit messages** — imperative, short first line (≤ 72 chars):

```
Add password hashing to user registration
Fix 500 error when email is missing
```

---

## 2. Project structure

| Rule | Why |
|---|---|
| New features go in `modules/<feature>/` with `controller/ service/ repository/ entity/ dto/ mapper/` | Same layout everywhere — no hunting for files |
| Controllers call services, never repositories | Business rules live in one place |
| Modules talk to other modules through their **service**, never their repository | Each module owns its own data |
| Entities never leave the service layer — return DTOs | Changing a table must not break the API |
| Shared code goes in `common/` only if **2+ modules** use it | Avoid a dumping ground of "maybe useful" code |

---

## 3. Java & Spring Boot

**Do**

- Constructor injection with `final` fields.
  ```java
  private final UserRepository userRepository;

  public UserService(UserRepository userRepository) {
      this.userRepository = userRepository;
  }
  ```
  *Why:* dependencies are explicit, immutable and easy to mock in tests.
- `record` for DTOs.
  *Why:* immutable, no boilerplate, `equals`/`toString` for free.
- Bean Validation on request DTOs (`@NotBlank`, `@Email`, `@Size`) and `@Valid` in the controller.
  *Why:* bad input is rejected with a clean 400 before it reaches business logic.
- `@Transactional` on **service** methods that write; `@Transactional(readOnly = true)` for reads.
  *Why:* the service method is the unit of work; read-only lets Hibernate skip dirty-checking.
- Throw `AppException` / `ResourceNotFoundException` with an `ErrorCode`.
  *Why:* `GlobalExceptionHandler` turns them into the standard error response automatically.
- Return `ApiResponse.ok(...)` from controllers; `PageResponse` for lists.
  *Why:* every endpoint answers in the same shape — the frontend handles it once.
- `Optional` from repository lookups, resolved with `.orElseThrow(...)`.
  *Why:* forces you to handle "not found" instead of getting a `NullPointerException`.

**Don't**

| Don't | Why |
|---|---|
| `@Autowired` on fields | Hidden dependencies; can't make them `final`; harder to test |
| `try { ... } catch (Exception e) { }` that swallows errors | Bugs disappear silently; the global handler already deals with errors |
| `System.out.println` | Use a logger (`LoggerFactory.getLogger(...)`) — it has levels and the request id |
| Return entities from controllers | Leaks internal fields (e.g. password hash) and lazy-loading errors |
| Business logic in controllers | Controllers only translate HTTP ⇄ service calls |
| `FetchType.EAGER` on relations | Loads half the database for one query — use `LAZY` and fetch what you need |
| Hard-coded secrets, URLs or passwords | They go in `.env` / `application.yml` placeholders |
| Commented-out code | Git remembers the old version — delete it |

---

## 4. Naming

| What | Style | Example |
|---|---|---|
| Classes | PascalCase noun | `UserService`, `CreateUserRequest` |
| Methods | camelCase verb | `createUser`, `findByEmail` |
| Constants | UPPER_SNAKE_CASE | `MAX_LOGIN_ATTEMPTS` |
| Packages | lowercase | `com.thesis.backend.modules.user` |
| DTOs | `<Action><Thing>Request` / `<Thing>Response` | `CreateUserRequest`, `UserResponse` |
| Tables | snake_case, plural | `users`, `order_items` |
| Columns | snake_case | `created_at`, `password_hash` |
| REST paths | `/api/v1/<plural-noun>` | `GET /api/v1/users/{id}` |
| JSON fields | camelCase | `createdAt` |

Names say **what** something is — no `data`, `temp`, `obj`, `doStuff()`, `Util2`.

---

## 5. Database

| Rule | Why |
|---|---|
| Every schema change is a new Flyway file `V<n>__<what>.sql` | The database history is reproducible on every machine |
| Never edit a migration that has already been merged | Flyway checksums would fail on everyone else's database |
| Tables for `BaseEntity` entities include `id`, `created_at`, `updated_at`, `version` | Hibernate validates the schema at startup |
| Add indexes for columns you search or join on | Queries stay fast as data grows |
| Unique rules (e.g. email) are enforced with a DB `UNIQUE` constraint too | Code checks alone can race; the database is the final guard |

---

## 6. Security

| Rule | Why |
|---|---|
| Passwords only via `PasswordEncoder` — never stored or logged in plain text | A leaked database must not leak passwords |
| Never log tokens, passwords or personal data | Logs are read by many people and kept for a long time |
| New public endpoints must be added to `SecurityConfig` on purpose | Everything is private by default — keep it that way |
| Check **ownership**: a user may only read/change their own data unless they have a role | Being logged in is not the same as being allowed |
| Validate all input — never trust the request body | Bad input is the root of most security bugs |

---

## 7. Tests

| Rule | Why |
|---|---|
| Every service method with logic gets a unit test | Proves the rule works and keeps it working |
| Every bug fix comes with a test that would have caught it | The same bug never comes back |
| Test names describe behaviour: `createUser_rejectsDuplicateEmail` | A failing test explains itself |
| `./gradlew test` must pass before the PR is merged | `main` is always in a working state |

---

## 8. Formatting

- 4 spaces, no tabs. Max line length ~120.
- Imports: no wildcards (`import java.util.*`); remove unused imports.
- One blank line between methods; no trailing whitespace.
- Use your IDE's **Reformat Code** before committing.

---

## ✅ Reviewer checklist

Copy into your review, tick what you checked:

```
- [ ] PR is small and does one thing; title and description are clear
- [ ] ./gradlew build passes
- [ ] Code is in the right module and layer (controller → service → repository)
- [ ] No entities returned from controllers; DTOs are records with validation
- [ ] Errors use AppException / ErrorCode; no swallowed exceptions
- [ ] Constructor injection; no field @Autowired; no System.out
- [ ] Schema changes are in a new Flyway migration
- [ ] No secrets, passwords or tokens in code or logs
- [ ] New endpoints: security rules are intentional; ownership is checked
- [ ] Tests cover the new logic / the fixed bug
- [ ] Names are clear; no commented-out code
```
