package com.fraudshield.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Reads database connection settings from db.properties and builds a JDBC URL (S4-T1).
 */
public final class PropertyUtil {

    private static final String DEFAULT_PROPERTY_FILE = "db.properties";

    private PropertyUtil() {
    }

    public static String getPropertyString() {
        return getPropertyString(DEFAULT_PROPERTY_FILE);
    }

    public static String getPropertyString(String propertyFilePath) {
        Properties props = loadProperties(propertyFilePath);
        String host = props.getProperty("hostname", "127.0.0.1").trim();
        String port = props.getProperty("port", "3306").trim();
        String dbName = props.getProperty("dbname", "FraudShieldDB").trim();
        String user = props.getProperty("username", "").trim();
        String password = props.getProperty("password", "").trim();

        return "jdbc:mysql://" + host + ":" + port + "/" + dbName
                + "?user=" + user + "&password=" + password
                + "&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    static Properties loadProperties(String propertyFilePath) {
        Properties props = new Properties();
        try (InputStream in = new FileInputStream(propertyFilePath)) {
            props.load(in);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read database property file: " + propertyFilePath, ex);
        }
        return props;
    }
}
