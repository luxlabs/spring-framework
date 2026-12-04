# LuxLabs spring-web 4.3.30.2.RELEASE

This release backports [Spring Framework's escaping fix for CVE-2026-59281](https://spring.io/security/cve-2026-59281/) to `org.springframework:spring-web:4.3.30.RELEASE`. The [upstream change](https://github.com/spring-projects/spring-framework/commit/ac0f8be0d821d0a51f02b4ef504755ff35ccd464) makes both unfiltered field-error accessors use the same HTML escaping as their filtered counterparts.

## Provenance

- Upstream Spring Framework `v4.3.30.RELEASE` resolves to `8e0d8f99e258cb4a2dd8bc2632c9881c51ed02bb`.
- The build uses the Maven Central binary and source JARs for `spring-web:4.3.30.RELEASE`. It compiles the modified `EscapedErrors.java` at Java 1.6 level, retains the other class files and resources, and assigns the new implementation version in the binary manifest.
- `published-pom.xml` retains the upstream dependency declarations and changes the project version to `4.3.30.2.RELEASE`.

## Build and verification

Run from the root of this branch with JDK 8 and Maven.

```sh
JAVA_HOME=/path/to/jdk8 mvn -B -f luxlabs/spring-web/pom.xml clean install
```

Set `-Djvm=/path/to/jdk11/bin/java` to run the regression tests on the TPS runtime. The tests cover escaping of ordinary text, preservation of error codes and the original binding result, and handling of empty results and optional messages.

The build creates the binary and source JARs in `luxlabs/spring-web/target/` and installs them with the publication POM under `org.springframework:spring-web:4.3.30.2.RELEASE`. The resulting module is intended to be used with the other Spring Framework modules at `4.3.30.RELEASE`.
