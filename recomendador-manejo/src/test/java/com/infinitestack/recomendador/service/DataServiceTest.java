package com.infinitestack.recomendador.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataServiceTest {

    @Test
    void defaultQueryReadsThePhysicalGoldTable() {
        assertTrue(DataService.defaultQuery("gold.sugarcane_productivity").contains("FROM gold.sugarcane_productivity"));
        assertTrue(DataService.defaultQuery("ISAPP.GOLD_SUGARCANE_PRODUCTIVITY")
            .contains("FROM ISAPP.GOLD_SUGARCANE_PRODUCTIVITY"));
    }

    @Test
    void numericHelpersAcceptOracleBigDecimal() {
        assertEquals(87.5d, DataService.toDouble(new BigDecimal("87.5")));
        assertEquals(3, DataService.toInt(new BigDecimal("3")));
    }
}
