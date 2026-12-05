package com.example.calculadoravlsm.logic

import org.junit.Test
import org.junit.Assert.*
import java.math.BigInteger

class VLSMCalculatorIPv6Test {

    @Test
    fun `conversion ipv6 completa a BigInteger y de vuelta es correcta`() {
        val big = VLSMCalculatorIPv6.ipv6ToBigInteger("2001:0db8:0000:0000:0000:0000:0000:0001")
        val back = VLSMCalculatorIPv6.bigIntegerToIpv6(big)
        // Se comprime automáticamente el bloque de ceros más largo
        assertEquals("2001:db8::1", back)
    }

    @Test
    fun `conversion ipv6 comprimida a BigInteger es correcta`() {
        val big1 = VLSMCalculatorIPv6.ipv6ToBigInteger("2001:db8:acad::")
        val big2 = VLSMCalculatorIPv6.ipv6ToBigInteger("2001:0db8:acad:0000:0000:0000:0000:0000")
        // Ambas representaciones deben producir el mismo valor numerico
        assertEquals(big2, big1)
    }

    @Test
    fun `direccion no especificada doble dos puntos es cero`() {
        val big = VLSMCalculatorIPv6.ipv6ToBigInteger("::")
        assertEquals(BigInteger.ZERO, big)
    }

    @Test
    fun `direccion ipv6 invalida con demasiados grupos lanza excepcion`() {
        assertThrows(VLSMInvalidSubnetException::class.java) {
            VLSMCalculatorIPv6.ipv6ToBigInteger("2001:db8:acad:1:2:3:4:5:6")
        }
    }

    @Test
    fun `direccion ipv6 sin doble dos puntos y con menos de 8 grupos lanza excepcion`() {
        assertThrows(VLSMInvalidSubnetException::class.java) {
            VLSMCalculatorIPv6.ipv6ToBigInteger("2001:db8:acad:1:2:3:4")
        }
    }

    @Test
    fun `calculo de prefijo para host unico es 128`() {
        assertEquals(128, VLSMCalculatorIPv6.calculatePrefixForAddresses(1, false))
    }

    @Test
    fun `calculo de prefijo para enlace punto a punto es 127`() {
        assertEquals(127, VLSMCalculatorIPv6.calculatePrefixForAddresses(2, false))
    }

    @Test
    fun `calculo de prefijo para LAN normal ya no topa en 64`() {
        // Ahora permitimos prefijos más largos que /64 para mayor flexibilidad matemática
        assertEquals(122, VLSMCalculatorIPv6.calculatePrefixForAddresses(50, false))
    }

    @Test
    fun `enmascaramiento de direccion base funciona correctamente`() {
        val address = VLSMCalculatorIPv6.ipv6ToBigInteger("2001:db8:acad:1::1")
        val masked = VLSMCalculatorIPv6.maskAddress(address, 64)
        assertEquals("2001:db8:acad:1::", VLSMCalculatorIPv6.bigIntegerToIpv6(masked))
    }

    @Test
    fun `caso clasico VLSM ipv6 con bloque grande 48`() {
        // 2001:db8:acad::/48 tiene espacio de sobra para varias subredes /64
        val requests = listOf(
            SubnetRequest("Sucursal A", 100),
            SubnetRequest("Sucursal B", 50),
            SubnetRequest("Enlace WAN", 2)
        )

        val results = VLSMCalculatorIPv6.calculate("2001:db8:acad::", 48, requests)

        assertEquals(3, results.size)

        // Sucursal A y B piden "hosts" normales.
        // A (100 hosts) -> 2^7=128 -> /121
        // B (50 hosts) -> 2^6=64 -> /122
        val wan = results.last()
        assertEquals("Enlace WAN", wan.name)
        assertEquals(127, wan.prefix)

        assertEquals(121, results[0].prefix)
        assertEquals(122, results[1].prefix)

        // La primera subred asignada debe iniciar exactamente en la red base enmascarada
        assertEquals("2001:db8:acad::", results[0].networkAddress)
    }

    @Test
    fun `rechaza subred ipv6 con 0 hosts`() {
        val requests = listOf(SubnetRequest("Invalida", 0))
        assertThrows(VLSMInvalidSubnetException::class.java) {
            VLSMCalculatorIPv6.calculate("2001:db8:acad::", 48, requests)
        }
    }

    @Test
    fun `lista vacia ipv6 lanza excepcion`() {
        assertThrows(VLSMInvalidSubnetException::class.java) {
            VLSMCalculatorIPv6.calculate("2001:db8:acad::", 48, emptyList())
        }
    }

    @Test
    fun `bloque ipv6 pequeno SI alcanza para varias subredes si no forzamos 64`() {
        // Un /64 como bloque base ahora SI tiene espacio para subredes mas pequeñas
        val requests = listOf(
            SubnetRequest("Red 1", 50),
            SubnetRequest("Red 2", 50)
        )
        val results = VLSMCalculatorIPv6.calculate("2001:db8:acad:1::", 64, requests)
        assertEquals(2, results.size)
        assertEquals(122, results[0].prefix)
        assertEquals(122, results[1].prefix)
    }

    @Test
    fun `host unico 128 asigna correctamente dentro de bloque 64`() {
        val requests = listOf(SubnetRequest("Servidor loopback", 1))
        val results = VLSMCalculatorIPv6.calculate("2001:db8:acad::", 64, requests)
        assertEquals(128, results[0].prefix)
        assertEquals("Estático", results[0].assignmentType)
    }

    @Test
    fun `bloque ipv6 grande 32 no desborda con BigInteger`() {
        // Este caso especificamente prueba que no hay overflow con bloques enormes
        val requests = listOf(SubnetRequest("Red gigante", 50))
        val results = VLSMCalculatorIPv6.calculate("2001:db8::", 32, requests)
        assertEquals(122, results[0].prefix)
        assertEquals("2001:db8::", results[0].networkAddress)
    }

    @Test
    fun `mantiene orden estable en empates ipv6`() {
        val requests = listOf(
            SubnetRequest("Primera", 30),
            SubnetRequest("Segunda", 30),
            SubnetRequest("Tercera", 30)
        )
        val results = VLSMCalculatorIPv6.calculate("2001:db8:acad::", 48, requests)
        assertEquals("Primera", results[0].name)
        assertEquals("Segunda", results[1].name)
        assertEquals("Tercera", results[2].name)
    }
}