# Plan: mTLS support for the ER>B webservice client

Status: implemented in 5.1.0-SNAPSHOT on 2026-12-17, except the live tests (no USP certificate yet). Target version **5.1.0**. Background in `README.md` of this
folder.

## Decisions

- The mTLS senders do **not** send the WSSE `UsernameToken` header to the new endpoint.
- The username/password classes are **not deprecated** for now; they stay available in parallel
  (decision 2026-12-17). Deprecation can follow once the new endpoint was tested (June 2027).
- mTLS gets its own sender classes `WS120SenderMTls` and `WS200SenderMTls`, shaped like the existing
  `WS120Sender` / `WS200Sender`. The shared code moves into abstract base classes per service.
- Version 5.0.2-SNAPSHOT becomes 5.1.0-SNAPSHOT (new API and deprecations).
- No USP test account is available yet (expected around June 2027). Live tests stay `@Ignore`d
  until then; everything else is covered by offline unit tests.

## Current state (5.0.2-SNAPSHOT)

- `AbstractWSSender` holds username + password (mandatory constructor arguments), invoice encoding,
  debug flag, trust-all-certificates, trust-all-hostnames and the namespace context.
- `WS120Sender` and `WS200Sender` each hold their own `ENDPOINT_URL_PRODUCTION` / `ENDPOINT_URL_TEST`
  (both `txm.portal.at`), a settable URL and an almost identical `WSClientConfig` setup:
  optional `setSSLSocketFactoryTrustAll ()` (hard-wired to TLS 1.2, no key managers), optional
  `setHostnameVerifierTrustAll ()`, and always `SOAPAddWSSEHeaderHandler` with username/password.
- `WSClientConfig.setSSLSocketFactory (SSLSocketFactory)` exists, so a custom `SSLContext` with a
  client key can be plugged in without changes to ph-wsclient.
- `ph-security` (`KeyStoreHelper`, `EKeyStoreType.PKCS12`) is already on the classpath via
  ph-wsclient -> ph-http; no new dependency is needed.

## Target class structure

```
AbstractWSSender<T>                    (existing) encoding, debug, trust flags, NSCtx,
 |                                      URL, shared WSClientConfig creation, auth hook
 +- AbstractWS120Sender<T>             (new) WS 1.2 deliverInvoice (Node + byte[]),
 |   |                                  error creation, modifyWSClientConfig
 |   +- WS120Sender                    username/password (WSSE), txm.portal.at URLs - deprecated
 |   +- WS120SenderMTls                PKCS#12 client certificate, erw.ws.usp.gv.at URLs
 +- AbstractWS200Sender<T>             (new) same for WS 2.0
     +- WS200Sender                    deprecated
     +- WS200SenderMTls

MTlsClientCredentials                  (new, final) client key store + password, certificate,
                                        expiry, SSLSocketFactory creation - used by both MTls senders
```

This keeps the existing API source and binary compatible: `WS120Sender` is still an
`AbstractWSSender <WS120Sender>`, constructors, setters, getters and constants keep their signatures.

## Steps

### 1. `AbstractWSSender`

- Add a protected no-argument constructor for senders without username/password.
- The `(username, password)` constructor stays, deprecated for removal (since 5.1.0); the two fields
  become `@Nullable`, the getters stay and are deprecated too, their `@Nonempty` contract is relaxed
  to "non-empty when created with username/password".
- Move the URL field (`getURL ()` / `setURL (URL)`) up from the two senders; each concrete sender
  passes its default URL to the constructor.
- New protected method `createWSClientConfig ()` with the setup currently duplicated in both senders:
  trust-all certificates, trust-all host names, then the overridable hook
  `protected void applyAuthentication (WSClientConfig)`. Default implementation: add
  `SOAPAddWSSEHeaderHandler` when username/password are present.
- `SOAPAddWSSEHeaderHandler` deprecated for removal.

### 2. `AbstractWS120Sender` / `AbstractWS200Sender`

- Contain everything currently in `WS120Sender` / `WS200Sender` except URLs and credentials:
  `_createError`, both `deliverInvoice` variants, `modifyWSClientConfig`, log messages.
- `deliverInvoice` uses `createWSClientConfig ()` and then `modifyWSClientConfig`, as today.

### 3. Old senders `WS120Sender` / `WS200Sender`

- Reduced to the constants and the `(username, password)` constructor.
- Class, constructor and `ENDPOINT_URL_*` constants deprecated for removal (since 5.1.0), Javadoc
  pointing to the MTls classes and the 2027-10-31 shutdown.

### 4. `MTlsClientCredentials`

- Factories: from a `KeyStore` + password, and from a PKCS#12 `IReadableResource` (or file) + a single
  password (file and key share it, as USP issues them). Loading via
  `KeyStoreHelper.loadKeyStoreDirect (EKeyStoreType.PKCS12, ...)`.
- Validation: exactly one private key entry, or an explicit alias; certificate present.
- Accessors: `getClientCertificate ()`, `getNotAfter ()`, `isExpired ()`,
  `isExpiringWithin (Duration)`.
- `createSSLSocketFactory (boolean bTrustAllCertificates)`: `SSLContext.getInstance ("TLS")`
  (TLS 1.3 with TLS 1.2 fallback), `KeyManagerFactory` over the key store, default trust managers or
  `TrustManagerTrustAll`. `setSSLSocketFactoryTrustAll ()` from ph-wsclient cannot be used because it
  drops the key managers.
- `toString ()` never prints password or key.

### 5. New senders `WS120SenderMTls` / `WS200SenderMTls`

- Constants `ENDPOINT_URL_PRODUCTION` / `ENDPOINT_URL_TEST` with the new URLs; production is the
  default.
- Constructor `(MTlsClientCredentials)`; getter for the credentials.
- Override `applyAuthentication`: set the SSL socket factory from the credentials, no WSSE header.
- Before sending: log a warning if the certificate expires within 30 days (USP's own threshold), an
  error if it already expired; the call is still attempted.

### 6. Cosmetics

- Javadoc of `isTrustAllHostnames ()` and the "Maybe required to trust txm.portal.at" comments refer
  to the old host; update them. The new server certificate chains to ISRG roots, so trust-all should
  not be needed.
- WSDL `soap:address` entries stay unchanged (wsimport input; the URL is set at runtime anyway).

### 7. Tests

- Test PKCS#12 generated once with `keytool -genkeypair -storetype PKCS12`, committed under
  `src/test/resources/`. Unit tests: credential loading (good/wrong password), alias detection,
  expiry accessors, `SSLSocketFactory` creation, `toString ()` not leaking the password, and no WSSE
  handler in the mTLS `WSClientConfig`.
- `WS120SenderMTlsTest` / `WS200SenderMTlsTest`: live tests against the test endpoints, `@Ignore`d,
  configured via `application.properties` (`ws.p12.path`, `ws.p12.password`). To be run once a USP
  account with a certificate exists (around June 2027).
- Existing username/password tests unchanged.

### 8. Version and documentation

- POM version 5.1.0-SNAPSHOT; README news entry renamed from `v5.0.2 - work in progress` to
  `v5.1.0 - work in progress` with bullets for the mTLS senders, `MTlsClientCredentials`, the new
  base classes and the deprecations.
- README: short mTLS usage example, the new URLs and the deadlines (2027-06-30 / 2027-10-31).
- The repository has no `CLAUDE.md`; nothing to update there.

### 9. Later (6.0.0, after 2027-10-31)

- Remove `WS120Sender`, `WS200Sender`, `SOAPAddWSSEHeaderHandler` and the username/password parts of
  `AbstractWSSender`; annotate them with `@ChangeNextMajorRelease` now.

## Open points

- The live behaviour of the new endpoint can only be verified once a USP certificate is available.
