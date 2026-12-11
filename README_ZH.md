# IoTDB Spring JDBC Starter

为 Spring Boot 3 自动创建单独命名的 JDBC `DataSource` 与 `JdbcTemplate`。

## 功能

- 仅在配置 JDBC URL 且驱动可用时启用自动配置。
- 通过 URL 和连接属性选择树模型或表模型方言。
- 与应用默认的 `DataSource` 和 `JdbcTemplate` 隔离。
- 复制任意驱动属性，并为每个连接应用凭据。

## 配置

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

Starter 会让 `model` 与 URL 的 `sql_dialect` 参数保持一致；若显式配置冲突，会在启动期间报错。默认使用 `tree`。

注入 `iotdbDataSource` 或 `iotdbJdbcTemplate` 具名 Bean。本模块不创建连接池，可按需接入所选连接池。

## 构建与测试

```sh
mvn test
```

测试使用轻量 JDBC 驱动，无需启动服务端。

## 上游来源

本项目是 [`sudo168/taos-datasource-springboot-starter`](https://github.com/sudo168/taos-datasource-springboot-starter) 的 Apache IoTDB 对应实现，该上游是面向 TDengine 的数据管道集成。上游仓未声明可复用的开源协议，因此本项目是面向 Apache IoTDB 独立编写的实现，仅参考上游的功能范围与行为，不含上游代码。
