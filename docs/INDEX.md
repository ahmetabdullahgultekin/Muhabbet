# Documentation index

Which document is authoritative for what. The rule for all of them: **the code and the issue tracker
win over any document**, and a count written in a document is a claim about a moment, not a fact.

Last checked 2026-11-29.

## Core documents

| Document | Answers | Status |
|---|---|---|
| [`../ROADMAP.md`](../ROADMAP.md) | How we version, what "done" means, **where the project stands** | **Authoritative.** "Where we are" is measured, last 2026-11-29 |
| [`RELEASE_PLAN.md`](RELEASE_PLAN.md) | What shipped in which version, what is planned, Play status | **Authoritative** for release process; "Planned" carries a dated banner |
| [`../CHANGELOG.md`](../CHANGELOG.md) | What each release changed, from the user's side, including known defects | **Authoritative.** Keep-a-Changelog format |
| [`../CLAUDE.md`](../CLAUDE.md) | Architecture, module rules, build/test commands, deployment facts, gotchas | **Authoritative** for conventions. Its long "Current Phase" narrative is historical — read the banner at the top first |
| [`../CONTRIBUTING.md`](../CONTRIBUTING.md) | Prerequisites, local run, branching, tests | **Authoritative** for onboarding; verified 2026-11-29 |
| [`api-contract.md`](api-contract.md) | REST envelope, auth, WebSocket discriminators, documented endpoints | **Partially current**: hosts and protocol are right; it documents 15 of 111 request mappings. Controllers under `backend/src/main/kotlin/com/muhabbet/*/adapter/in/web/` are the real list |
| [`qa/`](qa/) | ISO/IEC 25010 quality attributes, test strategy, UI/UX analysis | **Method current, numbers are a Feb 2026 snapshot** |
| [`design/muhabbet-design-system.md`](design/muhabbet-design-system.md) | The visual language: module layout, Copper palette, Manrope, motion, guardrails | **Authoritative** for UI. Supersedes `whatsapp-ui-clone-spec.md` |
| [`adr/`](adr/) | Architecture decision records | **Authoritative** for the decisions they cover |
| [`legal/`](legal/) | Privacy policy, KVKK disclosure/consent, terms, cookies | **Drafts** — their own headers say some claims no longer match where the data lives |
| [`PLAY_STORE_SETUP.md`](PLAY_STORE_SETUP.md) | Play service-account and publishing automation | **Current**; whether a track is live is not recorded in the repo |
| [`e2e-rollout-runbook.md`](e2e-rollout-runbook.md) | How E2E would be rolled out, gates and kill-switch | **Current, but E2E is flag-OFF**; treat any "enabled" reading as wrong until crypto is re-integrated |
| [`../TODO.md`](../TODO.md) | Pointer to the tracker | The **issue register is GitHub**: `gh issue list`, milestones, project board |

## Historical — kept for the reasoning, not the facts

These carry dated banners explaining what has moved. Do not plan from them.

| Document | Date | Why kept |
|---|---|---|
| [`HANDOFF_2026-08-16.md`](HANDOFF_2026-08-16.md) | 2026-08-15/16 | The audit that produced the "persist / read / mechanism" rule and the emulator rule |
| [`decisions.md`](decisions.md) | 2026-02-11 | Early architecture decisions |
| [`engineering-roadmap.md`](engineering-roadmap.md) | 2026-02-13 | Engineering sequencing argument |
| [`whatsapp-feature-gap-analysis.md`](whatsapp-feature-gap-analysis.md) | 2026-03-14 | Gap analysis before the de-cloning work |
| [`whatsapp-ui-clone-spec.md`](whatsapp-ui-clone-spec.md) | — | Explicitly **SUPERSEDED** by the design system |
| [`CODE_QUALITY_2026-06-05.md`](CODE_QUALITY_2026-06-05.md), [`TECH_STACK_REVIEW_2026-06-05.md`](TECH_STACK_REVIEW_2026-06-05.md), [`PRODUCT_ROADMAP_2026-06-06.md`](PRODUCT_ROADMAP_2026-06-06.md), [`PROD_READINESS_AND_PLAN_2026-06-06.md`](PROD_READINESS_AND_PLAN_2026-06-06.md) | 2026-06 | Point-in-time audits; several findings are fixed, some are open issues |
| [`findings/`](findings/) | 2026-06/07 | Session and audit records |

## Operational records

- [`natro-deployment.md`](natro-deployment.md) — the Natro/VDS deployment walkthrough. **Not the
  stack that runs today**: production is Hetzner, deployed with the repo-root `docker-compose.prod.yml`
  (see `CLAUDE.md` → "Deployment & Infrastructure"). Kept as a record of that migration.
- [`vds-provider-comparison.md`](vds-provider-comparison.md) — provider comparison, 2026-02-11.
- [`solo-mvp-sprint-plan.md`](solo-mvp-sprint-plan.md) — early sprint plan.
- [`site/`](site/) — the served legal/landing pages.

## Verifying a document still matches reality

There is no automated docs check in this repo. The manual gates:

1. Every path and command you keep must exist — `ls` the file, run `./gradlew tasks` for a task name.
2. Every version claim: `gradle/wrapper/gradle-wrapper.properties`, `build.gradle.kts`,
   `mobile/composeApp/build.gradle.kts`, `mobile/.../BuildInfo.kt`.
3. Every release claim: `git tag --sort=-v:refname | head` and
   `gh api repos/ahmetabdullahgultekin/Muhabbet/releases/latest`.
4. Every count: measure. `gh issue list --state open`, `backend/build/test-results/test/*.xml`.
