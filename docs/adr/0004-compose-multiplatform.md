# ADR-0004: Compose Multiplatform for All UI Targets

**Date:** 2026-05-19
**Status:** Accepted
**Context:** Choosing between shared code (Compose Multiplatform) and platform-specific UIs (SwiftUI, React, etc.).

## Problem

Supporting Android, iOS, Web, and Desktop clients traditionally means writing four separate UI projects in four different languages/frameworks, each with its own logic, testing, and maintenance burden.

## Decision

Use **Compose Multiplatform** to share UI code (and logic) across Android, iOS, Desktop (JVM), and Web (JS/Wasm) targets from a single codebase.

## Rationale

1. **Code reuse**: `FintechWorkbenchStore` and `App.kt` are written once; all platforms use the same business logic and UI widgets.
2. **Single test target**: UI tests apply to all platforms (vs testing SwiftUI separately from Material 3 separately from React).
3. **Consistent UX**: All platforms see the same workbench, payments form, activity log (within platform constraints).
4. **Faster development**: Bugfixes and feature additions apply to all platforms immediately.
5. **Aligned with shared types**: Clients import `shared` module and get typed payment DTOs; no JSON marshaling logic in UI code.

## Implementation

- `composeApp/src/commonMain/`: Shared UI code (App composables, Store state holder)
- `composeApp/src/{androidMain, iosMain, jvmMain, webMain}/`: Platform-specific launchers and native wrappers
- Material 3 theming provides consistent visual language across all platforms

## Consequences

- UI team must learn Compose paradigm (declarative, reactive)
- Compose Multiplatform ecosystem is younger than platform-native frameworks (fewer third-party libraries)
- Some platform-specific UX conventions may not be available (e.g., iOS bottom tab bar is not a Compose standard)
- iOS and Web builds still require platform-specific tooling (Xcode, npm/webpack)

## Alternatives Considered

1. **Platform-native UIs** (SwiftUI, Jetpack Compose, React, Flutter)
   - Pros: Full platform capabilities, native performance
   - Cons: 4x code, 4x testing, 4x maintenance, inconsistent UX

2. **React/Next.js for web + native apps** (Electron, React Native)
   - Pros: Partial code reuse, mature ecosystems
   - Cons: Web and mobile still diverge significantly, Electron is heavy

3. **Compose Multiplatform** (our choice)
   - Pros: Single codebase, consistent UX, fast iteration
   - Cons: Newer, fewer libraries

## Related Decisions

- ADR-0003: Contract-first shared types (UIs import shared module for type safety)
- ADR-0001: Use Ktor (server contract is stable and well-defined for clients)
