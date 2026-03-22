# schemata-validator-java

[![Test](https://github.com/nostrability/schemata-validator-java/actions/workflows/test.yml/badge.svg)](https://github.com/nostrability/schemata-validator-java/actions/workflows/test.yml)

Java validator for [Nostr](https://nostr.com/) JSON schemas. Uses [networknt json-schema-validator](https://github.com/networknt/json-schema-validator).

## When to use this
JSON Schema validation is [not suited for runtime hot paths](https://github.com/nostrability/schemata#what-is-it-not-good-for). Use in **CI and integration tests**.

## License
GPL-3.0-or-later
