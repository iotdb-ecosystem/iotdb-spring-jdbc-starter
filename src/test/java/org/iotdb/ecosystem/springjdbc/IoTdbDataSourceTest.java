package org.iotdb.ecosystem.springjdbc;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IoTdbDataSourceTest {
    private static final RecordingDriver DRIVER = new RecordingDriver();

    @BeforeAll
    static void registerDriver() throws SQLException {
        DriverManager.registerDriver(DRIVER);
    }

    @AfterAll
    static void deregisterDriver() throws SQLException {
        DriverManager.deregisterDriver(DRIVER);
    }

    @BeforeEach
    void clearRecordedConnections() {
        DRIVER.urls.clear();
        DRIVER.properties.clear();
    }

    @Test
    void addsTreeDialectAndForwardsCredentialsAndProperties() throws Exception {
        IoTdbProperties properties = properties("jdbc:iotdb://localhost:6667", "tree");
        properties.getProperties().put("fetch_size", "128");
        IoTdbDataSource dataSource = new IoTdbDataSource(properties);

        assertEquals("jdbc:iotdb://localhost:6667?sql_dialect=tree", dataSource.getUrl());
        dataSource.getConnection("reader", "secret").close();
        assertEquals(dataSource.getUrl(), DRIVER.urls.get(0));
        assertEquals("reader", DRIVER.properties.get(0).getProperty("user"));
        assertEquals("secret", DRIVER.properties.get(0).getProperty("password"));
        assertEquals("tree", DRIVER.properties.get(0).getProperty("sql_dialect"));
        assertEquals("128", DRIVER.properties.get(0).getProperty("fetch_size"));
    }

    @Test
    void supportsTableDialectAndExistingQueryParameters() throws Exception {
        IoTdbProperties properties = properties("jdbc:iotdb://localhost:6667?use_ssl=false", "table");
        IoTdbDataSource dataSource = new IoTdbDataSource(properties);
        assertEquals("jdbc:iotdb://localhost:6667?use_ssl=false&sql_dialect=table", dataSource.getUrl());
        dataSource.getConnection().close();
        assertEquals("table", DRIVER.properties.get(0).getProperty("sql_dialect"));
    }

    @Test
    void rejectsUnsupportedOrMismatchedConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new IoTdbDataSource(properties("jdbc:other://localhost:6667", "tree")));
        assertThrows(IllegalArgumentException.class,
                () -> new IoTdbDataSource(properties("jdbc:iotdb://localhost:6667?sql_dialect=table", "tree")));
        assertThrows(IllegalArgumentException.class,
                () -> new IoTdbDataSource(properties("jdbc:iotdb://localhost:6667", "mixed")));
    }

    @Test
    void implementsWrapperAndCloseContract() throws Exception {
        IoTdbDataSource dataSource = new IoTdbDataSource(properties("jdbc:iotdb://localhost:6667", "table"));
        assertEquals(dataSource, dataSource.unwrap(IoTdbDataSource.class));
        assertFalse(dataSource.isWrapperFor(Connection.class));
        dataSource.close();
        dataSource.getConnection().close();
    }

    private static IoTdbProperties properties(String url, String model) {
        IoTdbProperties properties = new IoTdbProperties();
        properties.setUrl(url);
        properties.setModel(model);
        properties.setDriverClassName(RecordingDriver.class.getName());
        return properties;
    }

    public static final class RecordingDriver implements Driver {
        private final List<String> urls = new ArrayList<>();
        private final List<Properties> properties = new ArrayList<>();

        @Override
        public Connection connect(String url, Properties info) {
            if (!acceptsURL(url)) return null;
            urls.add(url);
            Properties copy = new Properties();
            copy.putAll(info);
            properties.add(copy);
            return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                        if (method.getName().equals("close")) return null;
                        if (method.getName().equals("isClosed")) return false;
                        if (method.getReturnType().equals(boolean.class)) return false;
                        if (method.getReturnType().equals(int.class)) return 0;
                        if (method.getReturnType().equals(long.class)) return 0L;
                        return null;
                    });
        }

        @Override public boolean acceptsURL(String url) { return url != null && url.startsWith("jdbc:iotdb://"); }
        @Override public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) { return new DriverPropertyInfo[0]; }
        @Override public int getMajorVersion() { return 1; }
        @Override public int getMinorVersion() { return 0; }
        @Override public boolean jdbcCompliant() { return false; }
        @Override public Logger getParentLogger() { return Logger.getLogger("test"); }
    }
}
