package com.infinitestack.recomendador.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Destination database of the host (IS_DESTINATION_DB) and the credentials that go with it.
 *
 * Also resolves the physical name of a gold table, following the same rule as the
 * infinitestack-python-lib (gold_table_ref) and the back's CatalogDestinationNaming:
 * Postgres keeps the tier as a schema ({@code gold.x}); Oracle has no schema per tier, so the tier
 * becomes a prefix inside the connecting user's schema ({@code <USER>.GOLD_X}).
 */
@Component
public class DestinationDbProperties {

    private final String destination;
    private final String postgresUrl;
    private final String postgresUsername;
    private final String postgresPassword;
    private final String oracleUrl;
    private final String oracleUsername;
    private final String oraclePassword;

    public DestinationDbProperties(
        @Value("${infinitestack.destination.db:postgres}") String destination,
        @Value("${spring.datasource.url:}") String postgresUrl,
        @Value("${spring.datasource.username:}") String postgresUsername,
        @Value("${spring.datasource.password:}") String postgresPassword,
        @Value("${infinitestack.oracle.url:}") String oracleUrl,
        @Value("${infinitestack.oracle.username:}") String oracleUsername,
        @Value("${infinitestack.oracle.password:}") String oraclePassword
    ) {
        String normalized = destination == null ? "" : destination.trim().toLowerCase(Locale.ROOT);
        if (!normalized.equals("postgres") && !normalized.equals("oracle")) {
            throw new IllegalStateException(
                "Unsupported IS_DESTINATION_DB: '" + destination + "'. Use 'postgres' or 'oracle'.");
        }
        this.destination = normalized;
        this.postgresUrl = postgresUrl;
        this.postgresUsername = postgresUsername;
        this.postgresPassword = postgresPassword;
        this.oracleUrl = oracleUrl;
        this.oracleUsername = oracleUsername;
        this.oraclePassword = oraclePassword;
    }

    public boolean isOracle() {
        return destination.equals("oracle");
    }

    public String url() {
        return isOracle() ? oracleUrl : postgresUrl;
    }

    public String username() {
        return isOracle() ? oracleUsername : postgresUsername;
    }

    public String password() {
        return isOracle() ? oraclePassword : postgresPassword;
    }

    /** Environment variable that carries the URL, for the startup error message. */
    public String urlVariable() {
        return isOracle() ? "ORACLE_DATASOURCE_URL" : "SPRING_DATASOURCE_URL";
    }

    /**
     * Qualified physical name of a gold table, for raw SQL.
     * {@code goldTable("sugarcane_productivity")} → {@code gold.sugarcane_productivity} on Postgres,
     * {@code ISAPP.GOLD_SUGARCANE_PRODUCTIVITY} on Oracle.
     */
    public String goldTable(String logicalName) {
        if (logicalName == null || logicalName.isBlank() || logicalName.contains(".")) {
            throw new IllegalArgumentException("Logical gold table name without schema expected: " + logicalName);
        }
        if (!isOracle()) {
            return "gold." + logicalName.toLowerCase(Locale.ROOT);
        }
        if (oracleUsername == null || oracleUsername.isBlank()) {
            throw new IllegalStateException("ORACLE_DATASOURCE_USERNAME is not set: it is the gold schema on Oracle.");
        }
        return oracleUsername.toUpperCase(Locale.ROOT) + ".GOLD_" + logicalName.toUpperCase(Locale.ROOT);
    }
}
