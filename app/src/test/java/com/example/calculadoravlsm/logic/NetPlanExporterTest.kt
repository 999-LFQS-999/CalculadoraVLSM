package com.example.calculadoravlsm.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetPlanExporterTest {

    @Test
    fun prefixToMaskAndWildcard_matchStandardCidrs() {
        assertEquals("255.255.255.0", NetPlanExporter.prefixToMaskIPv4(24))
        assertEquals("255.255.255.252", NetPlanExporter.prefixToMaskIPv4(30))
        assertEquals("255.255.255.254", NetPlanExporter.prefixToMaskIPv4(31))
        assertEquals("255.255.255.255", NetPlanExporter.prefixToMaskIPv4(32))

        assertEquals("0.0.0.255", NetPlanExporter.prefixToWildcardIPv4(24))
        assertEquals("0.0.0.63", NetPlanExporter.prefixToWildcardIPv4(26))
    }

    @Test
    fun analyzeIPv4Utilization_computesExactFreeCidrs() {
        val subnets = VLSMCalculatorIPv4.calculate(
            baseNetwork = "192.168.10.0",
            basePrefix = 24,
            requests = listOf(
                SubnetRequest("Ventas", 100),
                SubnetRequest("Sistemas", 50)
            )
        )
        val summary = NetPlanExporter.analyzeIPv4Utilization("192.168.10.0", 24, subnets)
        assertEquals(256L, summary.totalBlockAddresses)
        assertEquals(192L, summary.allocatedAddresses)
        assertEquals(64L, summary.freeAddresses)
        assertEquals(75.0, summary.utilizationPercent, 0.01)
        assertEquals(listOf("192.168.10.192/26"), summary.freeCidrBlocks)
    }

    @Test
    fun exporters_emitValidCiscoIosCsvAndMarkdown() {
        val v4 = VLSMCalculatorIPv4.calculate(
            "10.0.0.0",
            24,
            listOf(SubnetRequest("LAN Oficinas", 60), SubnetRequest("Enlace WAN", 2, forceP2P31 = true))
        )
        val ciscoV4 = NetPlanExporter.exportCiscoIosIPv4("10.0.0.0/24", v4)
        assertTrue(ciscoV4.contains("interface GigabitEthernet0/0.10"))
        assertTrue(ciscoV4.contains("ip address 10.0.0.1 255.255.255.192"))
        assertTrue(ciscoV4.contains("ip dhcp pool LAN_OFICINAS"))
        // El enlace /31 P2P no debe generar pool DHCP
        assertEquals(false, ciscoV4.contains("ip dhcp pool ENLACE_WAN"))

        val csv = NetPlanExporter.exportCsvIPv4(v4)
        assertTrue(csv.contains("\"LAN Oficinas\",/26,255.255.255.192,0.0.0.63"))

        val md = NetPlanExporter.exportMarkdownIPv4("10.0.0.0/24", v4)
        assertTrue(md.contains("# Plan de Direccionamiento VLSM IPv4 (`10.0.0.0/24`)"))

        val v6 = VLSMCalculatorIPv6.calculate("2001:db8:acad::", 48, listOf(SubnetRequest("Campus", 120)))
        val ciscoV6 = NetPlanExporter.exportCiscoIosIPv6("2001:db8:acad::/48", v6)
        assertTrue(ciscoV6.contains("ipv6 unicast-routing"))
        assertTrue(ciscoV6.contains("ipv6 address "))
    }
}
