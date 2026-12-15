/**
 * Feature modules live here — one package per business capability (package-by-feature).
 * Each module is self-contained and follows the same layout:
 *
 * <pre>
 * modules/&lt;feature&gt;/
 * ├── controller/   REST endpoints (@RestController, /api/v1/&lt;feature&gt;) — thin, no business logic
 * ├── service/      business logic and @Transactional boundaries
 * ├── repository/   Spring Data JPA interfaces
 * ├── entity/       JPA entities (extend common.entity.BaseEntity)
 * ├── dto/          request/response records with Bean Validation annotations
 * └── mapper/       entity ⇄ DTO conversion (entities never leave the service layer)
 * </pre>
 *
 * Modules talk to each other through another module's service, never its repository.
 */
package com.thesis.backend.modules;
