# Muhabbet

Privacy-first messaging platform built for Turkey, with KVKK compliance and Kotlin across backend, mobile, and shared modules.

## Readme Languages

- English: [`README.en.md`](README.en.md)
- Türkçe: [`README.tr.md`](README.tr.md)

**Current release:** `v0.3.10` (tagged 2026-08-18, published 2026-08-21). Pre-1.0; 1.0.0 is reserved
for the first build that ships with end-to-end encryption switched on. The app is distributed as a
signed APK on the GitHub release until a Play listing exists.

## Quick Links

- Documentation index: [`docs/INDEX.md`](docs/INDEX.md)
- Product roadmap and where the project stands: [`ROADMAP.md`](ROADMAP.md)
- Release plan: [`docs/RELEASE_PLAN.md`](docs/RELEASE_PLAN.md)
- Changelog: [`CHANGELOG.md`](CHANGELOG.md)
- API contract: [`docs/api-contract.md`](docs/api-contract.md)
- Contributing: [`CONTRIBUTING.md`](CONTRIBUTING.md)
- QA docs: [`docs/qa/`](docs/qa/)

## Repository Structure

```text
muhabbet/
├── backend/   # Spring Boot + Kotlin modular monolith
├── shared/    # Kotlin Multiplatform shared contracts/models
├── mobile/    # Compose Multiplatform client (Android + iOS)
├── infra/     # Docker Compose, nginx, deploy scripts
└── docs/      # API, architecture, decisions, QA
```


---

## More from Ahmet Abdullah Gültekin

Personal portfolio + writing: **[ahmetabdullah.gultek.in](https://ahmetabdullah.gultek.in)**
LinkedIn: **[ahmet-abdullah-gultekin](https://www.linkedin.com/in/ahmet-abdullah-gultekin)**
