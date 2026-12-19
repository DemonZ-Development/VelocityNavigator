# Security Policy

## Supported Versions

Only the latest stable release line receives security fixes.

| Version | Supported |
| --- | --- |
| 4.6.x | Yes |
| 4.5.x and older | No |

## Reporting a Vulnerability

Do not open a public GitHub issue or post vulnerability details in Discord.

Report suspected security issues privately by email to **demonzdevelopment@gmail.com**. Include:

- Affected VelocityNavigator version and server software/version (Velocity, Paper, Purpur, Spigot, or Folia)
- Steps to reproduce or a minimal proof of concept
- Relevant config sections (with secrets, tokens, and passwords removed)
- Expected vs. actual behavior and impact

## What to Expect

- We aim to acknowledge reports within 48 hours.
- We will investigate and provide a status update or proposed fix timeline within 7 days.
- Once a patch is ready, we will publish a release and credit the reporter unless anonymity is requested.
- Please give us reasonable time to release a fix before disclosing details publicly.

## Scope Notes

Relevant areas include:

- Proxy authentication (`auth.toml`), password verification, session handling, and holding-lobby enforcement
- Bridge message authentication, menu/dialog callback tokens, and Redis registration HMAC verification
- Dashboard HTTP authentication and update-checker redirect/URL validation
