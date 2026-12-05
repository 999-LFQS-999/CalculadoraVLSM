package com.example.calculadoravlsm.logic

import java.math.BigInteger

/**
 * Calculadora VLSM para IPv6.
 * Usa BigInteger en todo el manejo de direcciones para evitar overflow,
 * ya que bloques como /48 o /32 exceden ampliamente lo que cabe en un Long.
 */
object VLSMCalculatorIPv6 {

    // 2^128 - 1 no lo necesitamos directo, pero sí 2^n para tamaños de bloque
    private val TWO = BigInteger.valueOf(2)

    /**
     * Punto de entrada principal.
     *
     * @param baseNetwork dirección base, ej "2001:db8:acad::"
     * @param basePrefix prefijo base, ej 48
     * @param requests lista de subredes pedidas (con hostsRequired usado como "tamaño deseado")
     */
    fun calculate(
        baseNetwork: String,
        basePrefix: Int,
        requests: List<SubnetRequest>
    ): List<SubnetResultIPv6> {

        if (requests.isEmpty()) {
            throw VLSMInvalidSubnetException("Debes agregar al menos una subred antes de calcular.")
        }
        requests.forEach {
            if (it.hostsRequired <= 0) {
                throw VLSMInvalidSubnetException(
                    "La subred '${it.name}' tiene ${it.hostsRequired} hosts. Debe ser 1 o más."
                )
            }
        }
        require(basePrefix in 0..128) { "El prefijo base IPv6 debe estar entre 0 y 128." }

        val baseNetworkBig = maskAddress(ipv6ToBigInteger(baseNetwork), basePrefix)
        val baseBlockSize = TWO.pow(128 - basePrefix)

        // Igual que en IPv4: ordenar de mayor a menor, orden estable para empates
        val sortedRequests = requests.sortedByDescending { it.hostsRequired }

        // En IPv6 lo habitual es asignar subredes en bloques "redondos" de prefijo.
        // Aquí interpretamos hostsRequired como cantidad de direcciones necesarias,
        // y buscamos el prefijo más chico (bloque más grande posible dentro de lo razonable)
        // que cubra esa cantidad, con casos especiales para 1 y 2 hosts.
        val subnetSizes = sortedRequests.map { request ->
            val prefix = calculatePrefixForAddresses(request.hostsRequired, request.forceP2P31)
            val blockSize = TWO.pow(128 - prefix)
            Triple(request, prefix, blockSize)
        }

        val totalRequired = subnetSizes.fold(BigInteger.ZERO) { acc, triple -> acc + triple.third }
        if (totalRequired > baseBlockSize) {
            val faltante = totalRequired - baseBlockSize
            throw VLSMInsufficientSpaceException(
                "El bloque base no alcanza. Se necesitan $totalRequired direcciones " +
                        "en total y el bloque solo tiene $baseBlockSize. Faltan $faltante direcciones."
            )
        }

        var nextFreeAddress = baseNetworkBig
        val results = mutableListOf<SubnetResultIPv6>()

        for ((request, prefix, blockSize) in subnetSizes) {
            val alignedStart = alignAddress(nextFreeAddress, blockSize)
            val networkAddress = alignedStart
            val lastAddress = alignedStart + blockSize - BigInteger.ONE

            // Referencia: primera dirección "usable" según convención (saltando la dirección de red,
            // que RFC 4291 reserva como Subnet-Router anycast). No es una restricción dura como en IPv4,
            // solo referencial para mostrar en la tabla.
            val firstUsableReference = if (blockSize > BigInteger.ONE) {
                networkAddress + BigInteger.ONE
            } else {
                networkAddress
            }

            val assignmentType = when {
                prefix == 128 -> "Estático"                 // host único, ej loopback o enlace muy específico
                prefix == 127 -> "Estático"                  // enlace punto a punto
                prefix >= 64 -> "SLAAC / DHCPv6"              // /64 es el estándar para LANs con autoconfiguración
                else -> "Estático / Enrutamiento"             // prefijos < 64 normalmente son agregación, no hosts finales
            }

            results.add(
                SubnetResultIPv6(
                    name = request.name,
                    prefix = prefix,
                    networkAddress = bigIntegerToIpv6(networkAddress),
                    firstUsableReference = bigIntegerToIpv6(firstUsableReference),
                    lastAddressReference = bigIntegerToIpv6(lastAddress),
                    assignmentType = assignmentType
                )
            )

            nextFreeAddress = alignedStart + blockSize
        }

        return results
    }

    /**
     * Calcula el prefijo IPv6 necesario. A diferencia de IPv4, aquí NO restamos
     * direcciones de red/broadcast porque IPv6 no tiene ese concepto de la misma forma.
     * - 1 dirección -> /128 (host único)
     * - 2 direcciones -> /127 estándar para enlaces punto a punto en IPv6 (no existe /31 aquí, eso es IPv4)
     * - resto -> el prefijo más chico que cubra 'addressesRequired' direcciones,
     *            pero con un mínimo práctico de /64 para cualquier cosa que no sea P2P o host único,
     *            que es la convención estándar de subnetting IPv6 para LANs.
     */
    internal fun calculatePrefixForAddresses(addressesRequired: Int, forceP2P31: Boolean): Int {
        if (addressesRequired == 1) return 128
        if (addressesRequired == 2) return 127

        // Buscamos el menor n tal que 2^n >= addressesRequired
        var n = 0
        while (TWO.pow(n) < BigInteger.valueOf(addressesRequired.toLong())) {
            n++
        }
        val calculatedPrefix = 128 - n

        // Eliminamos el forzado a /64 para permitir VLSM dentro de bloques más pequeños.
        // El usuario es responsable de seguir la convención de /64 para LANs si lo desea.
        return calculatedPrefix
    }

    /**
     * Aplica la máscara de red a una dirección BigInteger de 128 bits.
     */
    internal fun maskAddress(address: BigInteger, prefix: Int): BigInteger {
        if (prefix == 0) return BigInteger.ZERO
        if (prefix == 128) return address
        val shift = 128 - prefix
        return address.shiftRight(shift).shiftLeft(shift)
    }

    /**
     * Alinea una dirección al múltiplo de blockSize más cercano hacia arriba.
     */
    internal fun alignAddress(address: BigInteger, blockSize: BigInteger): BigInteger {
        val remainder = address.mod(blockSize)
        return if (remainder == BigInteger.ZERO) address else address + (blockSize - remainder)
    }

    /**
     * Convierte una dirección IPv6 (formato comprimido o expandido) a BigInteger de 128 bits.
     * Soporta la compresión "::" (relleno de ceros).
     */
    internal fun ipv6ToBigInteger(ip: String): BigInteger {
        val trimmed = ip.trim()
        val groups: List<String>

        if (trimmed.contains("::")) {
            val sides = trimmed.split("::")
            if (sides.size > 2) {
                throw VLSMInvalidSubnetException("Dirección IPv6 inválida: '$ip'")
            }
            val leftGroups = if (sides[0].isEmpty()) emptyList() else sides[0].split(":")
            val rightGroups = if (sides.size == 2 && sides[1].isNotEmpty()) sides[1].split(":") else emptyList()

            val missingGroups = 8 - (leftGroups.size + rightGroups.size)
            if (missingGroups < 0) {
                throw VLSMInvalidSubnetException("Dirección IPv6 inválida: '$ip', demasiados grupos.")
            }
            val zerosFill = List(missingGroups) { "0" }
            groups = leftGroups + zerosFill + rightGroups
        } else {
            groups = trimmed.split(":")
            if (groups.size != 8) {
                throw VLSMInvalidSubnetException(
                    "Dirección IPv6 inválida: '$ip' debe tener 8 grupos o usar '::'."
                )
            }
        }

        var result = BigInteger.ZERO
        for (group in groups) {
            val value = try {
                Integer.parseInt(group, 16)
            } catch (e: NumberFormatException) {
                throw VLSMInvalidSubnetException("Grupo hexadecimal inválido en '$ip': '$group'")
            }
            require(value in 0..0xFFFF) { "Grupo fuera de rango en '$ip': '$group'" }
            result = (result.shiftLeft(16)).or(BigInteger.valueOf(value.toLong()))
        }
        return result
    }

    /**
     * Convierte un BigInteger de 128 bits de vuelta a formato IPv6 comprimido simple.
     * Nota: aplica compresión básica (reemplaza el primer/mayor bloque de ceros consecutivos por "::"),
     * suficiente para mostrar resultados legibles en la app.
     */
    internal fun bigIntegerToIpv6(value: BigInteger): String {
        // Extraemos los 8 grupos de 16 bits cada uno
        val groups = IntArray(8)
        var remaining = value
        val mask = BigInteger.valueOf(0xFFFF)
        for (i in 7 downTo 0) {
            groups[i] = remaining.and(mask).toInt()
            remaining = remaining.shiftRight(16)
        }

        // Buscar la secuencia más larga de ceros consecutivos para comprimir con "::"
        var bestStart = -1
        var bestLength = 0
        var currentStart = -1
        var currentLength = 0

        for (i in groups.indices) {
            if (groups[i] == 0) {
                if (currentStart == -1) currentStart = i
                currentLength++
                if (currentLength > bestLength) {
                    bestLength = currentLength
                    bestStart = currentStart
                }
            } else {
                currentStart = -1
                currentLength = 0
            }
        }

        val hexGroups = groups.map { Integer.toHexString(it) }

        return if (bestLength > 1) {
            val before = hexGroups.subList(0, bestStart).joinToString(":")
            val after = hexGroups.subList(bestStart + bestLength, 8).joinToString(":")
            "$before::$after"
        } else {
            hexGroups.joinToString(":")
        }
    }
}