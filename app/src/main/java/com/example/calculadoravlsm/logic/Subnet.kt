package com.example.calculadoravlsm.logic

import java.io.Serializable

/**
 * Subred solicitada por el usuario, ANTES de calcular.
 * name: identificador dado por el usuario (ej. "Sucursal A")
 * hostsRequired: cantidad de hosts que esa subred necesita soportar
 * forceP2P31: true si el usuario elige /31 en vez de /30 para un enlace de 2 hosts
 */
data class SubnetRequest(
    val name: String,
    val hostsRequired: Int,
    val forceP2P31: Boolean = false
)

/**
 * Resultado YA CALCULADO de una subred IPv4.
 */
data class SubnetResultIPv4(
    val name: String,
    val hostsRequired: Int,
    val hostsAvailable: Int,
    val prefix: Int,
    val networkAddress: String,
    val firstUsable: String,
    val lastUsable: String,
    val broadcastAddress: String
) : Serializable

/**
 * Excepción específica para errores de validación de espacio VLSM.
 * La usamos en vez de una excepción genérica para poder capturarla
 * distinto en la UI y mostrar un mensaje claro al usuario.
 */
class VLSMInsufficientSpaceException(message: String) : Exception(message)

/**
 * Excepción para subredes con datos inválidos (ej. 0 hosts).
 */
class VLSMInvalidSubnetException(message: String) : Exception(message)


/**
 * Resultado YA CALCULADO de una subred IPv6.
 */
data class SubnetResultIPv6(
    val name: String,
    val prefix: Int,
    val networkAddress: String,
    val firstUsableReference: String,
    val lastAddressReference: String,
    val assignmentType: String // "SLAAC", "DHCPv6", "Estático" — informativo, elegido por reglas simples
) : Serializable