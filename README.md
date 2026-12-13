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
  <version>5.0.0</version>
</dependency>
```

# Tips and tricks

When importing this project into Eclipse, please ensure to run `mvn generate-sources` to generate all 
the JAXB classes required. They reside in `target/generated-sources/wsimport` and must be part of the
compilation.

# News and Noteworthy

v5.0.2 - work in progress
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
