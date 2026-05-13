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
7. [Final Summary](#7-final-summary)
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
```java
@Profile("jpa")
```
```java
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
```java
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
```java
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
Concurrent requests may bypass business guarantees.
### Fix
```java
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
