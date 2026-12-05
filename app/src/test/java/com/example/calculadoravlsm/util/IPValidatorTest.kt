package com.example.calculadoravlsm.util

import org.junit.Test
import org.junit.Assert.*

class IPValidatorTest {

    // ---------- IPv4 dirección ----------

    @Test
    fun `ipv4 valida pasa`() {
        assertEquals(ValidationResult.Valid, IPValidator.validateIPv4Address("192.168.1.0"))
    }

    @Test
    fun `ipv4 con menos de 4 octetos falla`() {
        val result = IPValidator.validateIPv4Address("192.168.1")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `ipv4 con octeto mayor a 255 falla`() {
        val result = IPValidator.validateIPv4Address("192.168.1.300")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `ipv4 con letras falla`() {
        val result = IPValidator.validateIPv4Address("192.168.uno.0")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `ipv4 con octeto vacio falla`() {
        val result = IPValidator.validateIPv4Address("192.168..1")
        assertTrue(result is ValidationResult.Invalid)
    }

    // ---------- IPv4 prefijo ----------

    @Test
    fun `prefijo ipv4 valido pasa`() {
        assertEquals(ValidationResult.Valid, IPValidator.validateIPv4Prefix("24"))
    }

    @Test
    fun `prefijo ipv4 negativo falla`() {
        assertTrue(IPValidator.validateIPv4Prefix("-1") is ValidationResult.Invalid)
    }

    @Test
    fun `prefijo ipv4 mayor a 32 falla`() {
        assertTrue(IPValidator.validateIPv4Prefix("33") is ValidationResult.Invalid)
    }

    // ---------- IPv4 combinado direccion+prefijo ----------

    @Test
    fun `ipv4 con prefijo completo valido pasa`() {
        assertEquals(ValidationResult.Valid, IPValidator.validateIPv4WithPrefix("192.168.1.0/24"))
    }

    @Test
    fun `ipv4 sin barra de prefijo falla`() {
        assertTrue(IPValidator.validateIPv4WithPrefix("192.168.1.0") is ValidationResult.Invalid)
    }

    // ---------- IPv6 dirección ----------

    @Test
    fun `ipv6 completa de 8 grupos pasa`() {
        val result = IPValidator.validateIPv6Address("2001:0db8:0000:0000:0000:0000:0000:0001")
        assertEquals(ValidationResult.Valid, result)
    }

    @Test
    fun `ipv6 comprimida con doble dos puntos pasa`() {
        assertEquals(ValidationResult.Valid, IPValidator.validateIPv6Address("2001:db8:acad::"))
    }

    @Test
    fun `ipv6 solo doble dos puntos pasa (direccion no especificada)`() {
        assertEquals(ValidationResult.Valid, IPValidator.validateIPv6Address("::"))
    }

    @Test
    fun `ipv6 con doble doble-dos-puntos falla`() {
        val result = IPValidator.validateIPv6Address("2001::db8::acad")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `ipv6 sin compresion y con menos de 8 grupos falla`() {
        val result = IPValidator.validateIPv6Address("2001:db8:acad:1:2:3:4")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `ipv6 con caracter invalido falla`() {
        val result = IPValidator.validateIPv6Address("2001:db8:acaZ::")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `ipv6 con grupo de mas de 4 hex falla`() {
        val result = IPValidator.validateIPv6Address("2001:db8:12345::")
        assertTrue(result is ValidationResult.Invalid)
    }

    // ---------- IPv6 prefijo ----------

    @Test
    fun `prefijo ipv6 valido pasa`() {
        assertEquals(ValidationResult.Valid, IPValidator.validateIPv6Prefix("48"))
    }

    @Test
    fun `prefijo ipv6 mayor a 128 falla`() {
        assertTrue(IPValidator.validateIPv6Prefix("129") is ValidationResult.Invalid)
    }

    // ---------- IPv6 combinado direccion+prefijo ----------

    @Test
    fun `ipv6 con prefijo completo valido pasa`() {
        assertEquals(ValidationResult.Valid, IPValidator.validateIPv6WithPrefix("2001:db8:acad::/48"))
    }

    @Test
    fun `ipv6 sin barra de prefijo falla`() {
        assertTrue(IPValidator.validateIPv6WithPrefix("2001:db8:acad::") is ValidationResult.Invalid)
    }
}