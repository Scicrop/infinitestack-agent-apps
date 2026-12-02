package com.infinitestack.recomendador.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DestinationDbPropertiesTest {

    private static DestinationDbProperties props(String destination, String oracleUser) {
        return new DestinationDbProperties(destination,
            "jdbc:postgresql://localhost:5432/postgres", "postgres", "pg-pass",
            "jdbc:oracle:thin:@localhost:1521/FREEPDB1", oracleUser, "ora-pass");
    }

    @Test
    void postgresKeepsTheTierAsSchema() {
        DestinationDbProperties db = props("postgres", "isapp");
        assertFalse(db.isOracle());
        assertEquals("gold.sugarcane_productivity", db.goldTable("sugarcane_productivity"));
        assertEquals("jdbc:postgresql://localhost:5432/postgres", db.url());
        assertEquals("postgres", db.username());
        assertEquals("SPRING_DATASOURCE_URL", db.urlVariable());
    }

    @Test
    void oracleUsesTheTierAsPrefixInTheUserSchema() {
        DestinationDbProperties db = props("oracle", "isapp");
        assertTrue(db.isOracle());
        // Same rule as the back's CatalogDestinationNaming, used when the IS promotes the gold.
        assertEquals("ISAPP.GOLD_SUGARCANE_PRODUCTIVITY", db.goldTable("sugarcane_productivity"));
        assertEquals("jdbc:oracle:thin:@localhost:1521/FREEPDB1", db.url());
        assertEquals("isapp", db.username());
        assertEquals("ora-pass", db.password());
        assertEquals("ORACLE_DATASOURCE_URL", db.urlVariable());
    }

    @Test
    void destinationIsCaseInsensitive() {
        assertTrue(props(" ORACLE ", "isapp").isOracle());
    }

    @Test
    void unknownDestinationFailsAtStartup() {
        assertThrows(IllegalStateException.class, () -> props("postgresql", "isapp"));
        assertThrows(IllegalStateException.class, () -> props("mysql", "isapp"));
    }

    @Test
    void oracleWithoutUserCannotResolveTheGoldSchema() {
        assertThrows(IllegalStateException.class, () -> props("oracle", "").goldTable("sugarcane_productivity"));
    }

    @Test
    void goldTableTakesTheLogicalName() {
        assertThrows(IllegalArgumentException.class, () -> props("postgres", "isapp").goldTable("gold.x"));
    }
}
