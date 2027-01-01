# Security Policy

## Reporting a Vulnerability

Please do **not** post API keys, personal audio recordings, or exploitable security vulnerabilities in public Issues or Pull Requests.

If you discover a security or privacy issue in **MindPulse AI (`ManDrishti`)**:

1. Open a private security advisory via this repository's **Security** tab (**Report a vulnerability**), if enabled.
2. Otherwise, open a minimal issue asking the maintainer for a private contact channel without sharing exploit details publicly.

## Security Notes

- `app/build.gradle.kts` currently signs `release` builds with the debug signing config. For public production distribution, use a private release keystore stored outside git (e.g., GitHub Actions Secrets).
- Never commit Gemini API keys, `local.properties`, `*.jks`, or `*.keystore` files.
