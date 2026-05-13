Schwarz IT Coupon-Service — Code Review

---
> **Overview**<br>
This document summarizes the findings from a detailed review of the Schwarz IT Coupon-Service codebase.
---
# Table of Contents

1. [Architectural Improvements](#1-architectural-improvements)
2. [Code Improvements](#2-code-improvements)
3. [Critical Bugs](#3-critical-bugs)
4. [Test Coverage Gaps](#4-test-coverage-gaps)
5. [Recommended Package Structure](#5-recommended-package-structure)
6. [Final Summary](#6-final-summary)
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
