package com.example.calculadoravlsm.logic

import org.junit.Test
import org.junit.Assert.*

class VLSMCalculatorIPv4Test {

    @Test
    fun `caso clasico de VLSM con tres subredes de distinto tamano`() {
        // Bloque base: 192.168.1.0/24 (256 direcciones)
        val requests = listOf(
            SubnetRequest("Sucursal A", 100), // necesita /25 (128 direcciones, 126 usables)
            SubnetRequest("Sucursal B", 50),  // necesita /26 (64 direcciones, 62 usables)
            SubnetRequest("Sucursal C", 20)   // necesita /27 (32 direcciones, 30 usables)
        )

        val results = VLSMCalculatorIPv4.calculate("192.168.1.0", 24, requests)

        assertEquals(3, results.size)

        val a = results[0]
        assertEquals("Sucursal A", a.name)
        assertEquals(25, a.prefix)
        assertEquals("192.168.1.0", a.networkAddress)
        assertEquals("192.168.1.1", a.firstUsable)
        assertEquals("192.168.1.126", a.lastUsable)
        assertEquals("192.168.1.127", a.broadcastAddress)
        assertEquals(126, a.hostsAvailable)

        val b = results[1]
        assertEquals(26, b.prefix)
        assertEquals("192.168.1.128", b.networkAddress)
        assertEquals("192.168.1.191", b.broadcastAddress)
        assertEquals(62, b.hostsAvailable)

        val c = results[2]
        assertEquals(27, c.prefix)
        assertEquals("192.168.1.192", c.networkAddress)
        assertEquals("192.168.1.223", c.broadcastAddress)
        assertEquals(30, c.hostsAvailable)
    }

    @Test
    fun `rechaza subred con 0 hosts`() {
        val requests = listOf(SubnetRequest("Invalida", 0))
        assertThrows(VLSMInvalidSubnetException::class.java) {
            VLSMCalculatorIPv4.calculate("192.168.1.0", 24, requests)
        }
    }

    @Test
    fun `permite subred de 1 host como caso especial 32`() {
        val requests = listOf(SubnetRequest("Loopback", 1))
        val results = VLSMCalculatorIPv4.calculate("10.0.0.0", 24, requests)
        assertEquals(32, results[0].prefix)
        assertEquals(1, results[0].hostsAvailable)
        assertEquals(results[0].networkAddress, results[0].firstUsable)
    }

    @Test
    fun `enlace punto a punto 2 hosts usa 30 por defecto`() {
        val requests = listOf(SubnetRequest("Enlace WAN", 2))
        val results = VLSMCalculatorIPv4.calculate("10.0.0.0", 24, requests)
        assertEquals(30, results[0].prefix)
        assertEquals(2, results[0].hostsAvailable)
    }

    @Test
    fun `enlace punto a punto 2 hosts con 31 si se solicita explicitamente`() {
        val requests = listOf(SubnetRequest("Enlace WAN", 2, forceP2P31 = true))
        val results = VLSMCalculatorIPv4.calculate("10.0.0.0", 24, requests)
        assertEquals(31, results[0].prefix)
        assertEquals(2, results[0].hostsAvailable)
        assertEquals(results[0].networkAddress, results[0].firstUsable)
        assertEquals(results[0].broadcastAddress, results[0].lastUsable)
    }

    @Test
    fun `rechaza cuando el espacio no alcanza`() {
        // /28 solo tiene 16 direcciones, pedir 100 hosts es imposible
        val requests = listOf(SubnetRequest("Demasiado grande", 100))
        val exception = assertThrows(VLSMInsufficientSpaceException::class.java) {
            VLSMCalculatorIPv4.calculate("192.168.1.0", 28, requests)
        }
        assertTrue(exception.message!!.contains("no alcanza"))
    }

    @Test
    fun `lista vacia lanza excepcion`() {
        assertThrows(VLSMInvalidSubnetException::class.java) {
            VLSMCalculatorIPv4.calculate("192.168.1.0", 24, emptyList())
        }
    }

    @Test
    fun `mantiene orden estable en empates de hosts`() {
        val requests = listOf(
            SubnetRequest("Primera", 30),
            SubnetRequest("Segunda", 30),
            SubnetRequest("Tercera", 30)
        )
        val results = VLSMCalculatorIPv4.calculate("192.168.1.0", 24, requests)
        assertEquals("Primera", results[0].name)
        assertEquals("Segunda", results[1].name)
        assertEquals("Tercera", results[2].name)
    }

    @Test
    fun `conversion ip a long y de vuelta es correcta`() {
        val long = VLSMCalculatorIPv4.ipToLong("192.168.1.1")
        assertEquals("192.168.1.1", VLSMCalculatorIPv4.longToIp(long))
    }

    @Test
    fun `ip invalida con octeto fuera de rango lanza excepcion`() {
        assertThrows(IllegalArgumentException::class.java) {
            VLSMCalculatorIPv4.ipToLong("192.168.1.300")
        }
    }

    @Test
    fun `enmascara ip de host en red base para no desbordar bloque`() {
        // 192.168.1.100/24 debe normalizarse a 192.168.1.0 antes de asignar 200 hosts (/24)
        val requests = listOf(SubnetRequest("LAN Principal", 200))
        val results = VLSMCalculatorIPv4.calculate("192.168.1.100", 24, requests)
        assertEquals("192.168.1.0", results[0].networkAddress)
        assertEquals("192.168.1.255", results[0].broadcastAddress)
    }
}