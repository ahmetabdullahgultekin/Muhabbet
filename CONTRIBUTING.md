# Contributing to Muhabbet

Thank you for considering contributing to Muhabbet! This document outlines the process and guidelines for contributing.

## Getting Started

### Prerequisites
- JDK 21 (the build and the runtime image both target Java 21)
- Android SDK (API 36 — `compileSdk` / `targetSdk`; `minSdk` is 26)
- Docker & Docker Compose (for backend services)
- Kotlin 2.4.10 (managed by the Gradle wrapper; you do not install it separately)

### Local Development Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com/ahmetabdullahgultekin/Muhabbet.git
   cd Muhabbet
   ```

2. **Start backend services:**
   ```bash
   cd infra
   docker compose up -d
   ```

3. **Run the backend** (from the repository root):
   ```bash
   OTP_MOCK_ENABLED=true ./gradlew :backend:bootRun
   ```

4. **Run the mobile app** (from the repository root; the Gradle path is `:mobile:composeApp`):
   ```bash
   ./gradlew :mobile:composeApp:installDebug
   ```

All Gradle commands in this document are run from the repository root unless stated otherwise.
On Windows use `cmd //c ".\gradlew.bat <task>"` — see `CLAUDE.md` → "Lessons Learned".

## Development Guidelines

### Architecture
- **Backend:** Modular monolith with Hexagonal Architecture (Ports & Adapters)
- **Mobile:** Compose Multiplatform with Clean Architecture
- **Shared:** Kotlin Multiplatform module for DTOs, models, and protocol

### Code Standards
Please read `CLAUDE.md` for detailed coding standards. Key points:
- Follow SOLID principles strictly
- No hardcoded strings in UI — use `stringResource(Res.string.*)`
- No `!!` (non-null assertion) — handle nulls properly
- Domain layer must be framework-agnostic
- All REST responses use the envelope pattern

### Branching Strategy
- `main` — release branch; only merged into, never pushed to directly
- `dev` — integration branch; short-lived work branches merge here, and `dev` merges to `main` in a
  release PR
- Topic branches, cut from `dev`: `feat/`, `fix/`, `docs/`, `ci/`, `chore/` + a short slug
  (for example `fix/823-reconnect-catch-up`)

### Commit Messages
Use conventional commits:
```
feat: add group voice calls
fix: resolve message ordering in chat
refactor: extract MessageMapper for DRY compliance
docs: update API contract for polls endpoint
```

### Pull Request Process
1. Create a topic branch from `dev`
2. Make your changes following the code standards
3. Ensure all tests pass
4. Submit a PR against `dev` with a clear description
5. Wait for code review

## Testing

Run from the repository root.

### Backend
```bash
./gradlew :backend:test
```
Some integration tests need Docker (Testcontainers) and Redis; without them those classes fail at
start-up rather than run. Read the counts from `backend/build/test-results/test/*.xml` — do not trust
a number written in a document.

### Shared (KMP)
```bash
./gradlew :shared:jvmTest
```

### Mobile
```bash
./gradlew :mobile:composeApp:testDebugUnitTest
```

### Cheap mobile compile gate
```bash
./gradlew :mobile:composeApp:compileCommonMainKotlinMetadata
```
UI guardrails (no Android SDK required):
```bash
./gradlew verifyUi
```

## Reporting Issues
- Use GitHub Issues for bug reports and feature requests
- Include reproduction steps for bugs
- For security vulnerabilities, see [SECURITY.md](SECURITY.md)

## License
By contributing, you agree that your contributions will be licensed under the MIT License.
