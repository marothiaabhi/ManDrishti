# Contributing to MindPulse AI (`ManDrishti`)

Thank you for your interest in contributing to **MindPulse AI** (`marothiaabhi/ManDrishti`)! Everyone is welcome to view the code, open issues, comment, and propose edits or improvements through **Pull Requests**.

> All changes to `main` are reviewed and approved by the repository maintainer before merging.

## How to Propose Changes

1. **Fork** this repository to your GitHub account.
2. **Create a branch** from `main`:
   ```bash
   git checkout -b feat/your-change-name
   ```
3. **Run unit tests and build locally** (requires JDK 17+ and Android SDK API 35):
   ```bash
   gradle testDebugUnitTest assembleDebug
   ```
4. **Preserve ethical & privacy safeguards**: keep consent notices intact and never commit audio recordings, Gemini API keys, `local.properties`, or signing keystores.
5. **Commit and push** to your fork, then open a **Pull Request** against `main` using the PR template.
