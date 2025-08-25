package dev.kratess.mychat.util;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

public class DataSourceUtil {
    private static DataSource dataSource;

    // Prevent instantiation
    private DataSourceUtil() {}

    public static DataSource getDataSource() {
        if (dataSource == null) {
            try {
                Context initContext = new InitialContext();
                Context envContext = (Context) initContext.lookup("java:/comp/env");
                dataSource = (DataSource) envContext.lookup("jdbc/mariaDB");
            } catch (NamingException e) {
                throw new RuntimeException("Failed to initialize DataSource", e);
            }
        }

        return dataSource;
    }
}