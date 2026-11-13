# LuxLabs spring-beans 4.3.30.1.RELEASE

Security fork of the single module `org.springframework:spring-beans` of Spring Framework 4.3.30.RELEASE. It closes CVE-2022-22965 by version; all other Spring modules stay at 4.3.30.RELEASE.

## Base

| Item | Value |
| --- | --- |
| Base | tag `v4.3.30.RELEASE`, commit `8e0d8f99e258cb4a2dd8bc2632c9881c51ed02bb` |
| Branch | `security/4.3.30.1` |
| Coordinates | `org.springframework:spring-beans:4.3.30.1.RELEASE` |
| Published POM | `luxlabs/spring-beans/published-pom.xml`: the Maven Central `spring-beans-4.3.30.RELEASE.pom` with only the version changed (same dependencies, scopes and optional flags) |

## Fix

`CachedIntrospectionResults` backports `002546b` from 5.3.18 ("Refine PropertyDescriptor filtering"):

- on `Class`, only `name` and the name variants (`simpleName`, `canonicalName`, `typeName`, ...) are exposed, so `class.module.classLoader` and similar paths can no longer be bound;
- properties of type `ClassLoader` or `ProtectionDomain` (or subtypes) are ignored, also when they come from implemented interfaces (Java 8 default methods).

The filter runs on every descriptor before and after generic type resolution (`buildGenericTypeAwarePropertyDescriptor`), in both introspection loops. A generic property inherited as `T getValue()`/`setValue(T)` is exposed with type `Object` by `ExtendedBeanInfo` (beans with fluent setters) and only resolves to `ClassLoader` or `ProtectionDomain` afterwards; `002546b` checks the main loop only before resolution.

Refinements of the same filter taken from 5.3.39:

- `Class` name variants must be of type `String`;
- `URL.getContent()` is not exposed as the `content` property.

Differences from 5.3.x, on purpose:

- the `Class` restriction is also applied to descriptors found on interfaces, so `Class` exposes nothing but its name variants (5.3.x lets `annotations`, `typeParameters` and similar in through `AnnotatedElement` and `GenericDeclaration`);
- the later 5.3.x relaxation that again allows `ClassLoader` properties with a setter is not taken: it restores compatibility rather than security;
- the 5.3.x exclusion of read-only `AutoCloseable` properties is not taken: it is not part of the CVE fix and `AutoCloseable` is a Java 7 API, while the 4.3 line compiles at Java 6 level.

Tests: `spring-beans/src/test/java/org/springframework/beans/CachedIntrospectionResultsPropertyFilterTests.java`. They fail on 4.3.30.RELEASE (on JDK 11 including `class.module.classLoader`) and pass on 4.3.30.1.

## Build of the single module

The Gradle 4.10.2 build of the 4.3.x line no longer resolves its build plugins (`repo.spring.io/plugins-release` answers 401), so `luxlabs/spring-beans/pom.xml` rebuilds the module with Maven from the repository sources, replicating `build.gradle`:

- `spring-beans/src/main/java` with javac, source and target 1.6, UTF-8 and the `-Xlint` list with `-Werror` of `compileJava`;
- `spring-beans-groovy` (merged into the published jar): Groovy stubs, javac, then groovyc 2.4.17, source and target 1.6;
- `META-INF/license.txt` and `notice.txt` from `src/dist`, expanded with the version and build year; manifest with `Implementation-Title`, `Implementation-Version` and `Created-By` as in the Gradle jar task;
- tests: `spring-beans/src/test` plus the `spring-core` test helpers that Gradle puts on the test classpath, source and target 1.8 with `-parameters`.

Build with JDK 8, as the 4.3.30 release (`Created-By: 1.8.0_232`):

```
JAVA_HOME=<jdk 8> mvn -B -f luxlabs/spring-beans/pom.xml install
```

Add `-Djvm=<jdk 11>/bin/java` to run the tests on JDK 11 (javac 11 rejects the main sources with `-Werror` because of new deprecation warnings). `install` installs the jar, the `-sources.jar` and `published-pom.xml`, not the build POM.

## Bytecode comparison

The jar built from the base sources with this POM was compared class by class with `spring-beans-4.3.30.RELEASE.jar` from Maven Central, using `javap -c -p -v` without the constant pool, the constant pool indexes and the file metadata:

- same 408 classes, all at class file version 50 (Java 6);
- 407 classes identical; `GroovyDynamicElementReader` differs only by an unused private synthetic field `$staticClassInfo$` emitted by the Gradle Groovy compilation;
- resources (`META-INF/spring.*`, XSD, DTD, images) byte-identical; `license.txt` and `notice.txt` differ only by the expanded version and year.

Between the base build and 4.3.30.1 the only class that differs is `CachedIntrospectionResults`.

## Use

Declare `spring-beans` 4.3.30.1.RELEASE next to the other Spring Framework 4.3.30.RELEASE modules, for example in `dependencyManagement`. It depends on `spring-core` 4.3.30.RELEASE and is binary compatible with 4.3.30.RELEASE.
