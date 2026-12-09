package org.iotdb.ecosystem.springjdbc;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IoTdbDataSource implements DataSource, AutoCloseable {
    private static final Pattern DIALECT = Pattern.compile("(?i)(?:[?&])sql_dialect=([^&]+)");
    private final String url;
    private final String username;
    private final String password;
    private final String driverClassName;
    private final String dialect;
    private final Map<String, String> connectionProperties;
    private volatile PrintWriter logWriter;

    public IoTdbDataSource(IoTdbProperties properties) {
        if (properties == null) {
            throw new IllegalArgumentException("IoTDB data source properties are required");
        }
        this.dialect = normalizeModel(properties.getModel());
        this.url = normalizeUrl(properties.getUrl(), dialect);
        this.username = properties.getUsername();
        this.password = properties.getPassword();
        this.driverClassName = properties.getDriverClassName();
        this.connectionProperties = new LinkedHashMap<>(properties.getProperties());
        this.connectionProperties.put("sql_dialect", dialect);
    }

    public String getUrl() { return url; }
    public String getDialect() { return dialect; }

    @Override
    public Connection getConnection() throws SQLException {
        return connect(username, password);
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return connect(username == null ? this.username : username,
                password == null ? this.password : password);
    }

    private Connection connect(String user, String secret) throws SQLException {
        if (driverClassName != null && !driverClassName.isBlank()) {
            try {
                Class.forName(driverClassName);
            } catch (ClassNotFoundException exception) {
                throw new SQLException("JDBC driver class was not found: " + driverClassName, exception);
            }
        }
        Properties properties = new Properties();
        connectionProperties.forEach((key, value) -> {
            if (key != null && value != null) properties.setProperty(key, value);
        });
        if (user != null) properties.setProperty("user", user);
        if (secret != null) properties.setProperty("password", secret);
        properties.setProperty("sql_dialect", dialect);
        return DriverManager.getConnection(url, properties);
    }

    private static String normalizeUrl(String rawUrl, String dialect) {
        if (rawUrl == null || !rawUrl.trim().toLowerCase().startsWith("jdbc:iotdb://")) {
            throw new IllegalArgumentException("URL must start with jdbc:iotdb://");
        }
        String normalized = rawUrl.trim();
        Matcher matcher = DIALECT.matcher(normalized);
        if (matcher.find()) {
            String configured = matcher.group(1);
            if (!dialect.equalsIgnoreCase(configured)) {
                throw new IllegalArgumentException("Configured model does not match the URL sql_dialect");
            }
            return normalized;
        }
        return normalized + (normalized.contains("?") ? "&" : "?") + "sql_dialect=" + dialect;
    }

    private static String normalizeModel(String model) {
        if (model == null || model.isBlank()) return "tree";
        String normalized = model.trim().toLowerCase();
        if (!normalized.equals("tree") && !normalized.equals("table")) {
            throw new IllegalArgumentException("Model must be tree or table");
        }
        return normalized;
    }

    @Override
    public PrintWriter getLogWriter() { return logWriter; }

    @Override
    public void setLogWriter(PrintWriter out) { this.logWriter = out; }

    @Override
    public void setLoginTimeout(int seconds) throws SQLException {
        if (seconds < 0) throw new SQLException("Login timeout cannot be negative");
        DriverManager.setLoginTimeout(seconds);
    }

    @Override
    public int getLoginTimeout() { return DriverManager.getLoginTimeout(); }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        return Logger.getLogger("org.apache.iotdb.jdbc");
    }

    @Override
    public <T> T unwrap(Class<T> type) throws SQLException {
        if (type != null && type.isInstance(this)) return type.cast(this);
        throw new SQLException("Data source does not wrap " + (type == null ? "null" : type.getName()));
    }

    @Override
    public boolean isWrapperFor(Class<?> type) { return type != null && type.isInstance(this); }

    @Override
    public void close() { }
}
