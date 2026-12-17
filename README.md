# erechnung.gv.at-webservice-client

<!-- ph-badge-start -->
[![Sonatype Central](https://maven-badges.sml.io/sonatype-central/com.helger.erechnung.gv.at/webservice-client/badge.svg)](https://maven-badges.sml.io/sonatype-central/com.helger.erechnung.gv.at/webservice-client/)
[![javadoc](https://javadoc.io/badge2/com.helger.erechnung.gv.at/webservice-client/javadoc.svg)](https://javadoc.io/doc/com.helger.erechnung.gv.at/webservice-client)

> If this project saved you some time or made your day a little easier, a star would mean a lot — it helps others find it too.
<!-- ph-badge-end -->

Utility classes and projects for the use with ER>B - the national Austrian Invoicing solution.
This project contains Webservice clients for both Webservice 1.2 and Webservice 2.0 and the JAXB
generated classes for the Webservice callback.

**Note**: this service is **NOT** affiliate with BRZ/Bundesrechenzentrum. If you have questions or issues, please raise an Issue here. BRZ support will not help you on this.

# Maven usage

Add the following to your pom.xml to use this artifact:

```xml
<dependency>
  <groupId>com.helger.erechnung.gv.at</groupId>
  <artifactId>webservice-client</artifactId>
  <version>5.1.0</version>
</dependency>
```

# Authentication via mTLS

ER>B switches the authentication of the Webservices from WS-Security username and password
(`txm.portal.at`) to mutual TLS (mTLS) with a client certificate (`erw.ws.usp.gv.at`).
The switch is mandatory from 2027-06-30, and username and password are no longer accepted from 2027-10-31.
The USP administrator of the company generates the client certificate in USP and downloads it as a
PKCS#12 file, protected by one password. The certificates are valid for at most 2 years.

Use `WS120SenderMTls` or `WS200SenderMTls` (since v5.1.0) instead of `WS120Sender` or `WS200Sender`. The old senders remain available in parallel until the switch-off:

```java
MTlsClientCredentials aCredentials = MTlsClientCredentials.createFromPkcs12 (new FileSystemResource ("usp-client.p12"),
                                                                             "password".toCharArray ());
WS200SenderMTls aSender = new WS200SenderMTls (aCredentials);
// Production endpoint is the default
aSender.setURL (WS200SenderMTls.ENDPOINT_URL_TEST);
DeliveryResponseType aResult = aSender.deliverInvoice (aInvoiceBytes, aAttachments, aSettings);
```

A warning is logged if the client certificate expires within 30 days.

# Tips and tricks

When importing this project into Eclipse, please ensure to run `mvn generate-sources` to generate all 
the JAXB classes required. They reside in `target/generated-sources/wsimport` and must be part of the
compilation.

# News and Noteworthy

v5.1.0 - 2026-12-17
* Added support for the mTLS authentication against the new ER>B endpoints at `erw.ws.usp.gv.at`
* Added the new classes `WS120SenderMTls` and `WS200SenderMTls` that authenticate with a client certificate and do not send the WS-Security header
* Added the new class `MTlsClientCredentials` to load the PKCS#12 client certificate as downloaded from USP
* Extracted the new abstract base classes `AbstractWS120Sender` and `AbstractWS200Sender`
* `WS120Sender` and `WS200Sender` with username and password remain available in parallel until the switch-off on 2027-10-31
* Requires at least ph-commons 12.9.2
* No longer an OSGI bundle
* Added the new class `CERechnungWebserviceClientVersion` in `webservice-client` with the constants `BUILD_VERSION` and `BUILD_TIMESTAMP`, read from the build-time generated `erechnung-webservice-client-version.properties`

v5.0.1 - 2025-11-16
* Updated to ph-commons 12.1.0
* Using JSpecify annotations

v5.0.0 - 2025-08-29
* Requires Java 17 as the minimum version
* Updated to ph-commons 12.0.0

v4.0.0
* uses Jakarta JAX-WS 4.0 as the baseline and requires at least Java 11


---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.
