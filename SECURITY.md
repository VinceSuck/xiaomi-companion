# Security Policy

## Supported Versions

| Version | Supported |
|---------|-----------|
| 1.0.x   | ✅ Yes |
| < 1.0   | ❌ No |

## Reporting a Vulnerability

Please do **not** open a public issue for security vulnerabilities.

Report vulnerabilities privately through
[GitHub Security Advisories](https://github.com/VinceSuck/xiaomi-companion/security/advisories/new)
for this repository. Include:

- A description of the vulnerability and its impact.
- Steps to reproduce or a proof of concept.
- Affected version(s) and Android version/device if relevant.
- Any suggested mitigation.

You can expect an acknowledgement within a few days. Confirmed issues will be
fixed as soon as practical and credited unless you prefer to remain anonymous.

## Scope

Xiaomi Companion has no network permission and communicates only with paired
Bluetooth earbuds. Areas of particular interest include:

- Bluetooth pairing, authentication (SAFER+) and protocol parsing bugs.
- Intent or exported-component issues that could expose widget actions or data.
- Release signing or supply-chain issues.

Please do not test against devices or earbuds you do not own or have permission
to use.
