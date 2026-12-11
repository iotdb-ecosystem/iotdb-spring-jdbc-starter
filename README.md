# Spring JDBC Starter for IoTDB

A Spring Boot 3 starter that creates a separately named JDBC `DataSource` and `JdbcTemplate` for Apache IoTDB.

## Features

- Auto-configures only when a JDBC URL is supplied and the JDBC driver is present.
- Supports the Tree and Table SQL dialects through the JDBC URL and connection properties.
- Keeps the IoTDB beans separate from an application's default `DataSource` and `JdbcTemplate`.
- Copies arbitrary driver properties and applies credentials per connection.

## Configuration

```yaml
spring:
  datasource:
    iotdb:
      url: jdbc:iotdb://localhost:6667
      model: table
      username: root
      password: change-me
      properties:
        fetch_size: "5000"
```

The starter aligns `model` with the `sql_dialect` URL option. An explicit conflicting URL option fails during startup. The default model is `tree`.

Use the named `iotdbDataSource` or `iotdbJdbcTemplate` beans when injecting them. This module does not create a connection pool; add the pool implementation of your choice if needed.

## Build and test

```sh
mvn test
```

Tests register a lightweight JDBC driver and do not require a running server.

## Provenance

This project is the Apache IoTDB counterpart of [`sudo168/taos-datasource-springboot-starter`](https://github.com/sudo168/taos-datasource-springboot-starter), a TDengine connector integration. The upstream repository publishes no reusable license, so this is an independent implementation written for Apache IoTDB and referenced for scope and behaviour only; no upstream code is included.
