# Security Policy

## Supported Versions

| Version | Supported |
| :--- | :--- |
| `1.0` (`main`) | Yes |

## Halo Connect Security Model

- **Disabled by Default**: The embedded `HaloConnectServer` does not start until the user explicitly enables **Halo Connect**.
- **TV-Side Approval**: New devices must present a single-use, 5-minute pairing token and be explicitly approved on the television via the physical remote (**Allow** / **Deny**).
- **Local Network Only**: HTTP and WebSocket requests validate `Host` against local/private IPv4, `.local`, and loopback addresses to mitigate DNS rebinding.
- **Rate Limiting & Revocation**: Pairing requests are rate-limited per client IP, and any remembered device can be revoked immediately from the **Halo Connect** screen.
- **Trusted-Network Notice**: Halo Remote communicates over unencrypted local HTTP (`http://<tv-ip>:8765`) because browsers do not trust self-signed LAN certificates without manual installation. Only use Halo Connect on trusted private home networks.

## Reporting a Vulnerability

Please report security issues privately through GitHub Security Advisories (or open an issue without posting exploit details or sensitive tokens if advisories are unavailable).
