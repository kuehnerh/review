Schwarz IT Coupon-Service — Code Review

---
> **Overview**<br>
This document summarizes the findings from a detailed review of the Schwarz IT Coupon-Service codebase.
---
# Table of Contents

1. [Architectural Improvements](#1-architectural-improvements)
2. [Code Improvements](#2-code-improvements)
3. [Critical Bugs](#3-critical-bugs)
4. [Performance Issues](#4-performance-issues)
5. [Test Coverage Gaps](#5-test-coverage-gaps)
6. [Recommended Package Structure](#6-recommended-package-structure)
---

# 1. Architectural Improvements
## 1.1 DTOs Import Domain Entities
### Problem
Several DTO classes directly import and interact with domain entities:
- `ApplyCouponResponseDto`
- `CreateCouponResponseDto`
- `GetCouponsResponseDto`
- `GetCouponApplicationsResponseDto`
- `BasketDto`
- `CreateCouponRequestDto`

This creates an unnecessary dependency from the API layer to the Domain layer.

### Recommendation

Move all mapping logic into a dedicated mapper class:
```text
api/
└── CouponApiMapper.java
```
This mapper should convert between domain entities and DTOs, ensuring that
DTOs should remain plain transport objects without domain knowledge.

---

## 1.2 `applicationCount` Does Not Belong on the Domain Entity
### Problem
The `applicationCount` field is derived from persistence logic and should not exist inside the core domain model.
### Recommendation
Remove it from Coupon and let the application service fetch the count separately 
and pass it as a plain int into the response DTO.

---
## 1.3 `CouponProvider` Is in the Wrong Package
Current Structure
```text
domain/usecase/CouponProvider.java
```
### Problem
`CouponProvider`  is an interface the domain calls to fetch data,
it belongs in domain/interfaces/, not domain/usecase/.
### Recommendation
Move to:
```text
domain/interfaces/
```
---
## 1.4 `CouponAppConfig` wires all three layers
### Problem
One config class knowing domain, JPA, and web becomes a maintenance burden.

### Recommendation
Split configuration into separate classes:
```text
infrastructure/config/
├── DomainConfig.java
├── JpaConfig.java
└── InMemoryConfig.java
```
---
## 1.5 Domain Exceptions Are Misplaced
### Problem
Domain exceptions currently live inside:
```text
domain/usecase/
```
Exceptions are domain concepts, not use case logic.
### Recommendation
Move them into:
```text
domain/exception/
```
Examples include:
`BusinessException`
`BasketValueTooLowException`
`CouponAlreadyExistsException`
`CouponCodeNotFoundException`

---
## 1.6 Missing Inbound Port Interface
### Problem
Controller depends on concrete class, making it hard to test.
### Recommendation
Introduce a CouponUseCase interface, so controller depends on that.

---
# 2. Code Improvements
## 2.1 Provider Switching via Comments
### Problem
Switching providers requires commenting/uncommenting beans.
In CouponAppConfig.java, on the two @Bean methods that register JpaCouponProvider and InMemoryCouponProvider.

### Recommendation
Use Spring Profiles:
```text
@Profile("jpa")
```
```text
@Profile("inmem")
```
---
## 2.2 Empty `registerCouponApplication()`
### Problem
`InMemoryCouponProvider` does not register applications, creating inconsistent behavior.
### Recommendation
Throw UnsupportedOperationException or implement a proper in-memory list to track applications.
Doing nothing makes the in-memory provider behave differently from JPA, hiding bugs during testing.

---
## 2.3 Negative Values Allowed in `AmountOfMoney`
### Problem
No validation prevents negative amounts.
### Recommendation
Add validation:
```text
if (amount.compareTo(BigDecimal.ZERO) < 0) {
   throw new IllegalArgumentException("Amount must not be negative");
}
```
---
## 2.4 Overlapping Basket Validation
### Problem
Both basketValue < discount and basketValue < minBasketValue throw the same exception, making it difficult to tell which rule failed.
### Recommendation
Enforce minBasketValue >= discount at coupon creation so the two conditions can never conflict,
or throw distinct exceptions so the caller knows exactly which rule was violated.

---
## 2.5 Error Messages Leak Internal Details
### Problem
Raw exception messages exposed to clients leak internal implementation details.
### Recommendation
Return a generic message to the client and log the full exception server-side.
```text
// Bad
return ResponseEntity.status(500).body(e.getMessage());

// Good
log.error("Coupon application failed", e);
return ResponseEntity.status(500).body("An unexpected error occurred.");

```
---
## 2.6 Missing `@Transactional` on Read Methods
### Problem
Lazy-loaded collections may trigger:
```text
LazyInitializationException
```
### Recommendation
Use Transactional on relevant read methods:
```text
@Transactional(readOnly = true)
```
---
## 2.7 Constructor Parameter Order Mismatch
### Problem
Constructor parameter order differs from field declaration order, making it easy to pass values to the wrong field silently.

### Recommendation
Align parameter order with field declarations, or use a builder to make construction explicit.

```text
// Fields declared as:
private final String code;
private final double discount;
private final double minBasketValue;

// Bad — order doesn't match field declaration
public Coupon(double discount, double minBasketValue, String code) { ... }

// Good — matches field declaration order
public Coupon(String code, double discount, double minBasketValue) { ... }

// Better — builder makes intent explicit
Coupon.builder()
    .code("SAVE10")
    .discount(10.0)
    .minBasketValue(50.0)
    .build();
```
---
## 2.8 No coupon expiry validation
### Problem
Coupon has no validFrom / validUntil fields 
expired coupons can be applied indefinitely with no time-based enforcement.
### Recommendation
```text
// Add to Coupon entity
private final Instant validFrom;
private final Instant validUntil;

// Add to applyCoupon() in CouponUseCases
Instant now = Instant.now();
if (coupon.getValidUntil() != null && now.isAfter(coupon.getValidUntil())) {
    throw new CouponExpiredException("Coupon " + couponCode + " has expired.");
}
if (coupon.getValidFrom() != null && now.isBefore(coupon.getValidFrom())) {
    throw new CouponNotYetValidException("Coupon " + couponCode + " is not yet valid.");
}
```
---
## 2.9 Swagger Exposed in Production
### Problem
No environment-specific Swagger config 
API docs and schema are publicly accessible in production.
### Recommendation
```text
# application-dev.properties
springdoc.swagger-ui.enabled=true
springdoc.api-docs.enabled=true

# application-prd.properties
springdoc.swagger-ui.enabled=false
springdoc.api-docs.enabled=false
```
---
## 2.10 No Input Validation on REST Layer
### Problem
CreateCouponRequestDto has no validation annotations 
null, blank, or negative values pass through to the domain silently.

### Recommendation
```text
// CreateCouponRequestDto
public record CreateCouponRequestDto(
    @NotBlank String code,
    @NotBlank String description,
    @Positive BigDecimal discount,
    @Positive BigDecimal minBasketValue
) {}

// CouponRestController
public ResponseEntity<?> createCoupon(@Valid @RequestBody CreateCouponRequestDto request) {}
```
---
## 2.11 Coupon Code Case Sensitivity Undefined
### Problem
here is no defined or enforced rule for coupon code casing 
"SAVE10" and "save10" can be created as two separate coupons silently. 
This is likely unintentional and could cause duplicate coupon confusion in production.

### Recommendation
Either enforce uppercase-only at the API boundary:

```text
// Option A — enforce uppercase on creation
@NotBlank
@Pattern(regexp = "[A-Z0-9_-]+", message = "Coupon code must be uppercase alphanumeric")
private String code;
```
Or explicitly document the intent if case-sensitivity is intentional:
```text
// Option B — document the rule clearly
/**
 * Coupon codes are case-sensitive. "SAVE10" and "save10" are treated as distinct coupons.
 * Codes should follow the format: uppercase alphanumeric only.
 */
```
---

# 3. Critical Bugs
## 3.1 `LazyInitializationException`
### Problem
`getCouponApplications()` accesses a lazily loaded collection 
without an active transaction and can cause causing a runtime crash.
### Fix :
Add:
```java
// Bad
public List<CouponApplication> getCouponApplications(String code) {
   return couponRepository.findByCode(code).getApplications(); // session already closed
}

// Good
@Transactional(readOnly = true)
public List<CouponApplication> getCouponApplications(String code) {
   return couponRepository.findByCode(code).getApplications();
}
```
or adjust fetch strategy appropriately.

---
## 3.2 `applyCoupon()` Is Not Atomic
### Problem
Validation and registration happen in separate operations,
a concurrent request can sneak in between them and bypass business rules.
### Risk
I found this particularly concerning because concurrent requests may bypass business guarantees.
### Fix
```text
// Bad
validateCoupon(code, basketValue);   // step 1
registerApplication(code, userId);   // step 2 — not protected

// Good
@Transactional
public void applyCoupon(String code, String userId, double basketValue) {
   validateCoupon(code, basketValue);
   registerApplication(code, userId);
}
```
Wrap the entire operation in a single transaction boundary.

---
## 3.3 `InMemoryCouponProvider` Is Not Thread-Safe
### Problem
`HashSet` allows race conditions under concurrent requests 
two threads can read and write simultaneously, corrupting state.
### Fix
Use:
`ConcurrentHashMap.newKeySet()`
or `Collections.synchronizedSet()`

```java
// Bad
private final Set<Coupon> coupons = new HashSet<>();

// Good
private final Set<Coupon> coupons = ConcurrentHashMap.newKeySet();
```
---

---
## 3.4 IllegalStateException Caught to Detect Duplicates
### Problem
CouponUseCases catches IllegalStateException and assumes it means a duplicate coupon 
any other runtime failure would be silently misidentified as a duplicate.
### Fix

```text
// Bad — too generic, masks other errors
} catch (IllegalStateException ex) {
        throw new CouponAlreadyExistsException(ex.getMessage());
        }

        // Good — throw specific exception
        throw new CouponAlreadyExistsException("Coupon already exists: " + coupon.getCode());
```

## 3.5 ApplicationJpaRepository Wrong Generic Type
### Problem
ApplicationJpaRepository declares JpaRepository<ApplicationJpaEntity, String> but the id field in ApplicationJpaEntity is long
calling findById() will throw a runtime error.
### Fix
Change to JpaRepository<ApplicationJpaEntity, Long>
```text
// Bad
public interface ApplicationJpaRepository extends JpaRepository<ApplicationJpaEntity, String> {}

// Good
public interface ApplicationJpaRepository extends JpaRepository<ApplicationJpaEntity, Long> {}
```
---
## 3.6 data.sql Not Idempotent
### Problem
Seed data is inserted on every startup with no existence check 
on restart it either fails with a duplicate key error or inserts duplicate rows depending on DB config.
### Fix
```text
-- Bad
INSERT INTO COUPON (CODE, DISCOUNT, ...) VALUES ('SAVE10', 10.00, ...);

-- Good
INSERT INTO COUPON (CODE, DISCOUNT, ...) 
SELECT 'SAVE10', 10.00, ... WHERE NOT EXISTS (
    SELECT 1 FROM COUPON WHERE CODE = 'SAVE10'
);
```
---

# 4. Performance Issues
## 4.1 N+1 Query Problem in `getCoupons()`
### Problem
Fetching all coupons and then accessing application count for each can trigger N+1 queries.
findAll() loads all coupons, then for each coupon jpaToDomain() calls getApplications().size()
triggering a separate SELECT per coupon to load its applications.

### Fix :
Use a JOIN FETCH or @Query to load applications in one query
or use @BatchSize to batch the secondary selects.
```text
// Bad — one extra SELECT per coupon row
couponJpaRepository.findAll().stream().map(this::jpaToDomain)

// Good — single query
@Query("SELECT c FROM CouponJpaEntity c LEFT JOIN FETCH c.applications")
List<CouponJpaEntity> findAllWithApplications();
```
---
## 4.2  Full collection loaded just to count in jpaToDomain()
### Problem
couponJpaEntity.getApplications().size() loads every ApplicationJpaEntity 
row into memory just to get a count.
### Fix
Query the count directly from the DB instead.
```text
// Bad — loads all rows to count
couponJpaEntity.getApplications().size()

// Good — single COUNT query
@Query("SELECT COUNT(a) FROM ApplicationJpaEntity a WHERE a.couponCode = :code")
long countByCouponCode(@Param("code") String code);
```
---
## 4.3   Double DB hit in getCouponApplications()
### Problem
'getCouponApplications()' first calls findById() to check existence, then accesses the lazy applications collection 
two separate queries when one would do.
### Fix
Fetch coupon and applications together in a single JOIN FETCH query.

---

## 4.4   Inefficient Database Access in `createCoupon()`
### Problem
`createCoupon()` checks for existing coupon by code, then saves a new one if not found.
This results in two queries: one SELECT to check existence, and one INSERT to create.
`createCoupon()` first calls `existsById()` and then `save()`, resulting in two separate database queries for a single operation.

This approach is  not concurrency-safe.
Under concurrent requests, two transactions could both pass the existence check before either insert occurs
leading to a race condition and possible duplicate insert attempts.
### Fix
Remove the manual `existsById()` check and rely on the database primary key / unique constraint to enforce uniqueness.
Handle duplicate insert attempts by catching `DataIntegrityViolationException` and translating it into a business-level exception such as:
```text
// Bad —  not race-safe
if (couponJpaRepository.existsById(coupon.getCode())) { throw ... }
couponJpaRepository.save(toPersist);

// Good — DB enforces uniqueness
try {
    return couponJpaRepository.save(toPersist);
} catch (DataIntegrityViolationException e) {
    throw new CouponAlreadyExistsException("Coupon already exists: " + coupon.getCode());
}

```
---
## 4.5 No @Transactional(readOnly = true) on read operations
### Problem
findAll(), findById() and getCouponApplications() have no @Transactional(readOnly = true)
Hibernate can't optimize dirty checking
and the connection pool can't route reads to a read replica.
### Fix
Add @Transactional(readOnly = true) to all read methods in JpaCouponProvider.
```text
@Transactional(readOnly = true)
public List<Coupon> findAll() { ... }

@Transactional(readOnly = true)
public Optional<Coupon> findById(String couponCode) { ... }
```
---
## 4.6 findById called twice in applyCoupon()
### Problem
Same coupon fetched from DB twice in the same request flow 
once to validate, once inside getCouponApplications().
### Fix
Fetch the coupon once
Pass the already-fetched Coupon downstream instead of re-querying.

---
## 4.7 Duplicate BasketValueTooLowException throws
### Problem
Two separate checks throw the same exception
validation logic is split, any change needs updating in two places.
### Fix
Consolidate into a single validateBasket(basket, coupon) method.

---

## 4.8 spring.jpa.open-in-view Enabled by Default
### Problem
Spring Boot enables open-in-view by default, keeping the JPA session open for the entire HTTP request lifecycle
holding DB connections longer than needed and masking missing @Transactional boundaries.
### Fix

```text
# Add to both property files
spring.jpa.open-in-view=false
```

Then ensure all DB access is explicitly wrapped in @Transactional

---

## 4.9 findAll() Has No Pagination
### Problem

findAll() loads every coupon in a single query with no limit 
as data grows this will exhaust memory and slow response times.
### Fix

```text
// Bad
List<Coupon> findAll();

// Good
Page<Coupon> findAll(Pageable pageable);
```
---
## 4.10  No Index on APPLICATION.COUPON_CODE
### Problem

Every getCouponApplications() and count query does a full table scan on the APPLICATION table
performance degrades as application records grow.
### Fix

```text
@Table(name = "APPLICATION", indexes = @Index(columnList = "COUPON_CODE"))
public class ApplicationJpaEntity { ... }
```
---

# 5. Test Coverage Gaps
## 5.1 Missing Boundary Test
### Missing Case
```text
basketValue == discount
```
should be tested explicitly.
```text
@Test
void applyCoupon_shouldSucceed_whenBasketValueEqualsDiscount() {
    Basket basket = new Basket(AmountOfMoney.of(10.00));
    Coupon coupon = new Coupon("SAVE10", AmountOfMoney.of(10.00), AmountOfMoney.of(0.00));
    assertDoesNotThrow(() -> useCases.applyCoupon(basket, coupon.getCode()));
}
```
---
## 5.2 Tests Are Not True Unit Tests
### Problem
`CouponUseCasesTests` uses a real provider implementation instead of mocks.
it's an integration test disguised as a unit test.
A real provider failure will fail the use case test for the wrong reason.
### Recommendation
```text
// Bad — real implementation
CouponProvider provider = new InMemoryCouponProvider();

// Good — mock isolates use case logic
CouponProvider provider = Mockito.mock(CouponProvider.class);
when(provider.findById("SAVE10")).thenReturn(Optional.of(testCoupon));

```
---
## 5.3 Missing Exception Handler Tests
### Problem
CouponExceptionHandler has no tests
wrong status codes or leaking internal error details would go unnoticed.
### Recommendation
Add tests verifying:
  - response format
  - status code
  - safe error messaging
```text
@Test
void shouldReturn500_withGenericMessage_onUnexpectedException() {
    // verify status = 500
    // verify body = "An unexpected error occurred."
    // verify raw exception message is absent from response
}
```
# 6. Recommended Package Structure
```text
it.schwarz.jobs.review.coupon/
│
├── api/
│   ├── CouponRestController.java        # depends on CouponUseCase interface only
│   ├── CouponExceptionHandler.java
│   ├── CouponApiMapper.java             # all DTO ↔ domain mapping here
│   └── dto/
│       ├── ApplyCouponRequestDto.java
│       ├── ApplyCouponResponseDto.java
│       ├── CreateCouponRequestDto.java
│       ├── CreateCouponResponseDto.java
│       ├── GetCouponsResponseDto.java
│       └── GetCouponApplicationsResponseDto.java
│
├── domain/
│   ├── entity/
│   │   ├── Coupon.java                  # no applicationCount
│   │   ├── CouponApplications.java
│   │   ├── AmountOfMoney.java           # add negative value guard
│   │   ├── Basket.java
│   │   └── ApplicationResult.java
│   ├── exception/                       # moved from domain/usecase/
│   │   ├── BusinessException.java
│   │   ├── BasketValueTooLowException.java
│   │   ├── CouponAlreadyExistsException.java
│   │   └── CouponCodeNotFoundException.java
│   ├── interfaces/
│   │   ├── CouponUseCase.java           # input — controller depends on this
│   │   └── CouponProvider.java          # output — infra implements this
│   └── usecase/
│       └── CouponUseCases.java          # implements CouponUseCase
│
├── infrastructure/
│   ├── config/
│   │   ├── DomainConfig.java            # wires CouponUseCases
│   │   ├── JpaConfig.java               # @Profile("jpa") — wires JpaCouponProvider
│   │   └── InMemoryConfig.java          # @Profile("inmem") — wires InMemoryCouponProvider
│   ├── jpa/
│   │   ├── JpaCouponProvider.java       # implements CouponProvider
│   │   ├── CouponJpaEntity.java
│   │   ├── ApplicationJpaEntity.java
│   │   ├── CouponJpaRepository.java     # add findAllWithApplications() JOIN FETCH
│   │   └── ApplicationJpaRepository.java # add countByCouponCode()
│   └── inmem/
│       └── InMemoryCouponProvider.java  # implements CouponProvider, ConcurrentHashMap
│
└── CouponApp.java
```
Key changes from your proposed structure:

- provider/inmem/ moved under infrastructure/inmem/ 
  - it's an infrastructure concern, not a top-level package.
- domain/port/out/ renamed to domain/interfaces/ 
  - clearer naming without hexagonal jargon.
- No separate inbound/outbound split inside interfaces/ 
  - at this service's scale, one package is sufficient; the interface names (CouponUseCase vs CouponProvider) make the direction self-evident.
- CouponApiMapper added explicitly 
  - owns all mapping so DTOs stay as plain transport objects.

---

