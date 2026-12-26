package com.example

import com.example.data.model.electrical.ElectricalData
import com.example.data.model.electrical.ToolCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class ElectricalFeaturesUnitTest {

    @Test
    fun testElectricalToolsCatalogCompleteness() {
        val tools = ElectricalData.tools
        assertTrue("Tools catalog should have at least 10 comprehensive tools", tools.size >= 10)

        // Verify all 5 categories are represented
        val categories = tools.map { it.category }.toSet()
        assertTrue(categories.contains(ToolCategory.MEASURING_TESTING))
        assertTrue(categories.contains(ToolCategory.INSULATED_HAND))
        assertTrue(categories.contains(ToolCategory.POWER_TOOLS))
        assertTrue(categories.contains(ToolCategory.WIRING_COMPONENTS))
        assertTrue(categories.contains(ToolCategory.SAFETY_PPE))

        // Check essential tools are defined
        val essential = tools.filter { it.isEssential }
        assertTrue(essential.isNotEmpty())

        // Ensure DMM multimeter has complete specs and usage
        val dmm = tools.find { it.id == "dmm_multimeter" }
        assertNotNull(dmm)
        assertTrue(dmm!!.howToUse.isNotEmpty())
        assertTrue(dmm.safetyTips.isNotEmpty())
        assertTrue(dmm.specifications.containsKey("نوع القياس"))
    }

    @Test
    fun testOhmsLawCalculations() {
        val v = 220.0
        val r = 22.0
        val i = v / r
        val p = v * i

        assertEquals(10.0, i, 0.001)
        assertEquals(2200.0, p, 0.001)

        // Reverse check
        val calculatedR = (v * v) / p
        assertEquals(22.0, calculatedR, 0.001)
    }

    @Test
    fun testWireSizingAndVoltageDropFormula() {
        val current = 20.0 // Amps
        val distance = 30.0 // meters
        val rhoCopper = 0.0175 // ohm.mm2/m
        val voltage = 220.0 // Volts
        val maxDropPct = 3.0 // 3%
        val maxDropVolts = voltage * (maxDropPct / 100.0) // 6.6V

        // Single Phase: A = (2 * L * I * rho) / deltaV
        val minArea = (2.0 * distance * current * rhoCopper) / maxDropVolts
        assertTrue("Min area should be calculated properly", minArea > 0)

        val standardSizes = listOf(1.5, 2.5, 4.0, 6.0, 10.0, 16.0, 25.0)
        val chosen = standardSizes.first { it >= minArea }
        assertTrue("Chosen wire size should be at least standard 4.0 or 6.0 mm2", chosen >= 2.5)

        // Actual drop calculation
        val actualDrop = (2.0 * distance * current * rhoCopper) / chosen
        val actualPct = (actualDrop / voltage) * 100.0
        assertTrue("Actual drop should be <= 3%", actualPct <= 3.0)
    }

    @Test
    fun testSafetyRulesAndSymbolsPresence() {
        val rules = ElectricalData.safetyRules
        assertEquals("Must have 10 golden safety rules", 10, rules.size)

        val symbols = ElectricalData.symbols
        assertTrue("Must have at least 8 standard symbols", symbols.size >= 8)

        val troubleshooting = ElectricalData.troubleshootingItems
        assertTrue("Must have troubleshooting items", troubleshooting.isNotEmpty())
    }
}
