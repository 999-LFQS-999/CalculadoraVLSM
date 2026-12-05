package com.example.calculadoravlsm.logic

/**
 * Calculadora VLSM para IPv4.
 * Kotlin puro, sin dependencias de Android, para poder testear con JUnit normal.
 */
object VLSMCalculatorIPv4 {

    /**
     * Punto de entrada principal.
     *
     * @param baseNetwork dirección de red base, ej "192.168.1.0"
     * @param basePrefix prefijo base, ej 24
     * @param requests lista de subredes pedidas por el usuario (SIN ordenar, el algoritmo ordena internamente)
     * @return lista de resultados calculados, en el mismo orden en que fueron asignados los bloques
     */
    fun calculate(
        baseNetwork: String,
        basePrefix: Int,
        requests: List<SubnetRequest>
    ): List<SubnetResultIPv4> {

        // 1. Validar que no haya subredes vacías o con 0 hosts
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

        // 2. Convertir la red base a Long y enmascarar bits de host segun basePrefix
        val baseMask = if (basePrefix == 0) 0L else (-1L shl (32 - basePrefix)) and 0xFFFFFFFFL
        val baseNetworkLong = ipToLong(baseNetwork) and baseMask
        val baseBlockSize = 1L shl (32 - basePrefix) // tamaño total del bloque base, ej /24 -> 256

        // 3. Ordenar de mayor a menor cantidad de hosts requeridos.
        //    sortedByDescending es un sort ESTABLE en Kotlin, así que los empates
        //    mantienen su orden de inserción original.
        val sortedRequests = requests.sortedByDescending { it.hostsRequired }

        // 4. Calcular, para cada subred, el prefijo y tamaño de bloque necesario
        val subnetSizes = sortedRequests.map { request ->
            val prefix = calculatePrefixForHosts(request.hostsRequired, request.forceP2P31)
            val blockSize = 1L shl (32 - prefix)
            Triple(request, prefix, blockSize)
        }

        // 5. VALIDAR ESPACIO ANTES DE ASIGNAR NADA
        val totalRequired = subnetSizes.sumOf { it.third }
        if (totalRequired > baseBlockSize) {
            val faltante = totalRequired - baseBlockSize
            throw VLSMInsufficientSpaceException(
                "El bloque base no alcanza. Se necesitan $totalRequired direcciones " +
                        "en total y el bloque solo tiene $baseBlockSize. Faltan $faltante direcciones."
            )
        }

        // 6. Asignar direcciones secuencialmente, alineando cada bloque a su propio tamaño
        var nextFreeAddress = baseNetworkLong
        val results = mutableListOf<SubnetResultIPv4>()

        for ((request, prefix, blockSize) in subnetSizes) {
            val alignedStart = alignAddress(nextFreeAddress, blockSize)

            val networkAddress = alignedStart
            val broadcastAddress = alignedStart + blockSize - 1

            // Casos especiales de rango usable
            val (firstUsable, lastUsable, hostsAvailable) = when {
                blockSize == 1L -> {
                    // /32: la única dirección ES la de red, no hay usable "aparte"
                    Triple(networkAddress, networkAddress, 1L)
                }
                blockSize == 2L -> {
                    // /31 RFC 3021: ambas direcciones son usables, sin red/broadcast tradicional
                    Triple(networkAddress, broadcastAddress, 2L)
                }
                else -> {
                    // Caso normal: red y broadcast reservados, el resto es usable
                    Triple(networkAddress + 1, broadcastAddress - 1, blockSize - 2)
                }
            }

            results.add(
                SubnetResultIPv4(
                    name = request.name,
                    hostsRequired = request.hostsRequired,
                    hostsAvailable = hostsAvailable.toInt(),
                    prefix = prefix,
                    networkAddress = longToIp(networkAddress),
                    firstUsable = longToIp(firstUsable),
                    lastUsable = longToIp(lastUsable),
                    broadcastAddress = longToIp(broadcastAddress)
                )
            )

            nextFreeAddress = alignedStart + blockSize
        }

        return results
    }

    /**
     * Calcula el prefijo necesario para soportar N hosts requeridos.
     * - 1 host  -> /32 (caso especial, sin red/broadcast)
     * - 2 hosts -> /30 estándar, o /31 si el usuario lo pide explícitamente (RFC 3021)
     * - N hosts normales -> el prefijo más chico que soporte N hosts usables (2^n - 2 >= N)
     */
    internal fun calculatePrefixForHosts(hostsRequired: Int, forceP2P31: Boolean): Int {
        if (hostsRequired == 1) return 32
        if (hostsRequired == 2 && forceP2P31) return 31

        var n = 2
        while ((1L shl n) - 2 < hostsRequired) {
            n++
        }
        return 32 - n
    }

    /**
     * Alinea una dirección al múltiplo de blockSize más cercano hacia arriba.
     * Garantiza que cada subred empiece en un límite válido para su tamaño.
     */
    internal fun alignAddress(address: Long, blockSize: Long): Long {
        val remainder = address % blockSize
        return if (remainder == 0L) address else address + (blockSize - remainder)
    }

    /**
     * Convierte "192.168.1.0" a su representación Long de 32 bits.
     */
    internal fun ipToLong(ip: String): Long {
        val octets = ip.trim().split(".")
        require(octets.size == 4) { "Dirección IPv4 inválida: $ip" }
        var result = 0L
        for (octet in octets) {
            val value = octet.toIntOrNull()
                ?: throw VLSMInvalidSubnetException("Octeto inválido en '$ip': '$octet'")
            require(value in 0..255) { "Octeto fuera de rango en '$ip': $value" }
            result = (result shl 8) or value.toLong()
        }
        return result
    }

    /**
     * Convierte un Long de 32 bits de vuelta a formato "a.b.c.d".
     */
    internal fun longToIp(value: Long): String {
        val a = (value shr 24) and 0xFF
        val b = (value shr 16) and 0xFF
        val c = (value shr 8) and 0xFF
        val d = value and 0xFF
        return "$a.$b.$c.$d"
    }
}