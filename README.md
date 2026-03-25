# schemata-validator-java

[![Test](https://github.com/nostrability/schemata-validator-java/actions/workflows/test.yml/badge.svg)](https://github.com/nostrability/schemata-validator-java/actions/workflows/test.yml)
[![License](https://img.shields.io/badge/license-GPL--3.0--or--later-blue?style=flat-square)](LICENSE)

Java validator for [Nostr](https://nostr.com/) protocol JSON schemas. Built on [`schemata-java`](https://github.com/nostrability/schemata-java) and [networknt json-schema-validator](https://github.com/networknt/json-schema-validator) (Draft 7).

## Overview

`schemata-validator-java` wraps the `schemata-java` embedded JSON Schema definitions with networknt validation, exposing ready-to-use static methods for common Nostr data structures. It validates Nostr events by kind, NIP-11 relay information documents, and relay/client protocol messages.

Validation results separate hard errors (schema violations) from soft warnings (missing schemas for unknown kinds).

## When to use this

JSON Schema validation is [not suited for runtime hot paths](https://github.com/nostrability/schemata#what-is-it-not-good-for). Use this in:

- **CI pipelines** catching schema drift during builds
- **Integration tests** for clients and relays
- **JUnit suites** verifying event construction correctness

## Installation

**Via JitPack** (recommended):

```kotlin
// build.gradle.kts
repositories {
    maven("https://jitpack.io")
}

dependencies {
    testImplementation("com.github.nostrability:schemata-validator-java:v0.1.0")
}
```

**Local development** (composite build):

```kotlin
// settings.gradle.kts
includeBuild("../schemata-java")
```

Requires JDK 17+.

## Quick Start

```java
import nostrability.schemata.validator.SchemataValidator;

String event = String.format(
    "{\"id\":\"%s\",\"pubkey\":\"%s\",\"created_at\":1700000000," +
    "\"kind\":1,\"tags\":[],\"content\":\"hello world\",\"sig\":\"%s\"}",
    "a".repeat(64), "b".repeat(64), "c".repeat(128)
);

var result = SchemataValidator.validateNote(event);
assert result.valid() : "Errors: " + result.errors();
// result.errors() is empty, result.warnings() may flag unknown kinds
```

## API

All methods are static on `SchemataValidator`. Data is passed as JSON strings.

### `SchemataValidator.validate(schemaJson, dataJson)`

```java
public static ValidationResult validate(String schemaJson, String dataJson)
```

Low-level validator. Compiles a JSON Schema with networknt (Draft 7) and validates `dataJson` against it. Strips nested `$id`/`$schema` fields from the schema to prevent resolution issues. Use `validateNote`, `validateNip11`, or `validateMessage` for common cases.

| Parameter | Type | Description |
|-----------|------|-------------|
| `schemaJson` | `String` | A JSON Schema document as a JSON string |
| `dataJson` | `String` | The data to validate as a JSON string |

### `SchemataValidator.validateNote(eventJson)`

```java
public static ValidationResult validateNote(String eventJson)
```

Validates a Nostr event against the schema for its `kind`. The schema is looked up from `schemata-java` using the key `kind{N}Schema`. Returns a warning (not an error) if no schema exists for the given kind.

| Parameter | Type | Description |
|-----------|------|-------------|
| `eventJson` | `String` | A Nostr event as a JSON string |

### `SchemataValidator.validateNip11(docJson)`

```java
public static ValidationResult validateNip11(String docJson)
```

Validates a NIP-11 relay information document — the metadata object a relay serves at its HTTP endpoint — against the `nip11Schema`.

| Parameter | Type | Description |
|-----------|------|-------------|
| `docJson` | `String` | A NIP-11 relay info document as a JSON string |

### `SchemataValidator.validateMessage(msgJson, subject, slug)`

```java
public static ValidationResult validateMessage(String msgJson, Subject subject, String slug)
```

Validates a Nostr protocol message against the schema for the given subject and message type. The schema key is constructed as `{subject}{Slug}Schema` (e.g., `relayNoticeSchema` for `subject=RELAY`, `slug="notice"`).

| Parameter | Type | Description |
|-----------|------|-------------|
| `msgJson` | `String` | The protocol message as a JSON string |
| `subject` | `Subject` | Message origin: `Subject.RELAY` or `Subject.CLIENT` |
| `slug` | `String` | Message type name (e.g., `"notice"`, `"event"`, `"ok"`) |

### `SchemataValidator.getSchema(key)`

```java
public static String getSchema(String key)
```

Looks up a schema by key from the `schemata-java` registry. Returns `null` if the key doesn't exist.

| Parameter | Type | Description |
|-----------|------|-------------|
| `key` | `String` | Schema registry key (e.g., `"kind1Schema"`, `"pTagSchema"`) |

### `ValidationResult`

```java
public record ValidationResult(
    boolean valid,
    List<ValidationError> errors,
    List<ValidationError> warnings
) {}
```

- `valid` — `true` if the data passes all schema constraints
- `errors` — schema violations; empty when `valid` is `true`
- `warnings` — unknown kind / missing schema alerts

### `ValidationError`

```java
public record ValidationError(
    String instancePath,
    String keyword,
    String message,
    String schemaPath
) {}
```

### `Subject`

```java
public enum Subject {
    RELAY, CLIENT;
}
```

## Usage Examples

**Event validation:**

```java
String event = "{\"id\":\"" + "a".repeat(64) + "\",\"pubkey\":\"" + "b".repeat(64) +
    "\",\"created_at\":1700000000,\"kind\":1,\"tags\":[],\"content\":\"hello\"," +
    "\"sig\":\"" + "c".repeat(128) + "\"}";
var result = SchemataValidator.validateNote(event);
assertTrue(result.valid());
```

**NIP-11 validation:**

```java
var result = SchemataValidator.validateNip11(
    "{\"name\":\"My Relay\",\"supported_nips\":[1,11]}"
);
assertTrue(result.valid());
```

**Protocol message validation:**

```java
var result = SchemataValidator.validateMessage(
    "[\"NOTICE\",\"rate limited\"]",
    SchemataValidator.Subject.RELAY,
    "notice"
);
assertTrue(result.valid());
```

**Direct schema lookup:**

```java
String schema = SchemataValidator.getSchema("kind1Schema");
assertNotNull(schema);
```

## Known Limitations

- **Partial kind coverage:** Only event kinds with a corresponding schema in `@nostrability/schemata` can be validated. `validateNote` returns a warning (not an error) when no schema exists for the given kind.
- **No recursive content validation:** The `content` field of events containing stringified JSON (e.g., kind 0 metadata) is not recursively validated.
- **Alpha accuracy:** False positives and negatives are possible. The underlying schemas are in active development.

## Related Packages

- [`schemata-java`](https://github.com/nostrability/schemata-java) — Java data package containing embedded schemas and registry
- [`schemata-validator-kt`](https://github.com/nostrability/schemata-validator-kt) — Kotlin/JVM validator (same underlying library)
- [`@nostrability/schemata`](https://github.com/nostrability/schemata) — canonical language-agnostic schema definitions
- [`@nostrwatch/schemata-js-ajv`](https://github.com/sandwichfarm/nostr-watch/tree/next/libraries/schemata-js-ajv) — JavaScript/TypeScript validator implementation

## License

[GPL-3.0-or-later](LICENSE)
