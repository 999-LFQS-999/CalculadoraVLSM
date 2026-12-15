package com.example.calculadoravlsm.logic

import kotlin.math.roundToInt

data class IPv4UtilizationSummary(
    val totalBlockAddresses: Long,
    val allocatedAddresses: Long,
    val freeAddresses: Long,
    val utilizationPercent: Double,
    val totalHostsRequired: Long,
    val totalHostsAvailable: Long,
    val freeCidrBlocks: List<String>
)

object NetPlanExporter {

    fun prefixToMaskIPv4(prefix: Int): String {
        require(prefix in 0..32) { "Prefijo IPv4 inválido: $prefix" }
        val mask = if (prefix == 0) 0L else (-1L shl (32 - prefix)) and 0xFFFFFFFFL
        return VLSMCalculatorIPv4.longToIp(mask)
    }

    fun prefixToWildcardIPv4(prefix: Int): String {
        require(prefix in 0..32) { "Prefijo IPv4 inválido: $prefix" }
        val mask = if (prefix == 0) 0L else (-1L shl (32 - prefix)) and 0xFFFFFFFFL
        val wildcard = mask xor 0xFFFFFFFFL
        return VLSMCalculatorIPv4.longToIp(wildcard)
    }

    fun analyzeIPv4Utilization(
        baseNetwork: String,
        basePrefix: Int,
        results: List<SubnetResultIPv4>
    ): IPv4UtilizationSummary {
        require(basePrefix in 0..32) { "Prefijo base IPv4 inválido: $basePrefix" }
        val baseMask = if (basePrefix == 0) 0L else (-1L shl (32 - basePrefix)) and 0xFFFFFFFFL
        val baseStart = VLSMCalculatorIPv4.ipToLong(baseNetwork) and baseMask
        val totalBlockAddresses = 1L shl (32 - basePrefix)
        val baseEnd = baseStart + totalBlockAddresses - 1L

        val allocatedAddresses = results.sumOf { 1L shl (32 - it.prefix) }
        val freeAddresses = (totalBlockAddresses - allocatedAddresses).coerceAtLeast(0L)
        val rawPct = if (totalBlockAddresses > 0L) (allocatedAddresses.toDouble() / totalBlockAddresses.toDouble()) * 100.0 else 0.0
        val utilizationPercent = (rawPct * 10.0).roundToInt() / 10.0

        val totalHostsRequired = results.sumOf { it.hostsRequired.toLong() }
        val totalHostsAvailable = results.sumOf { it.hostsAvailable.toLong() }

        // Descomponer el rango libre continuo posterior al último bloque asignado en prefijos CIDR exactos
        val lastAllocatedEnd = results.maxOfOrNull {
            VLSMCalculatorIPv4.ipToLong(it.networkAddress) + (1L shl (32 - it.prefix)) - 1L
        } ?: (baseStart - 1L)

        val freeCidrBlocks = mutableListOf<String>()
        var cursor = lastAllocatedEnd + 1L
        while (cursor <= baseEnd) {
            val remaining = baseEnd - cursor + 1L
            var hostBits = 32
            while (hostBits > 0) {
                val blockSize = 1L shl hostBits
                if (blockSize <= remaining && cursor % blockSize == 0L) {
                    break
                }
                hostBits--
            }
            val blockSize = 1L shl hostBits
            val freePrefix = 32 - hostBits
            freeCidrBlocks.add("${VLSMCalculatorIPv4.longToIp(cursor)}/$freePrefix")
            cursor += blockSize
        }

        return IPv4UtilizationSummary(
            totalBlockAddresses = totalBlockAddresses,
            allocatedAddresses = allocatedAddresses,
            freeAddresses = freeAddresses,
            utilizationPercent = utilizationPercent,
            totalHostsRequired = totalHostsRequired,
            totalHostsAvailable = totalHostsAvailable,
            freeCidrBlocks = freeCidrBlocks
        )
    }

    private fun safePoolSlug(raw: String, fallback: String): String {
        val clean = raw.trim().replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_')
        return clean.ifEmpty { fallback }
    }

    fun exportCiscoIosIPv4(
        baseCidr: String,
        results: List<SubnetResultIPv4>,
        parentInterface: String = "GigabitEthernet0/0"
    ): String {
        val sb = StringBuilder()
        sb.append("! =========================================================\n")
        sb.append("! Cisco IOS Router-on-a-Stick Config — Red Base $baseCidr\n")
        sb.append("! Generado por Calculadora VLSM Studio v2.0\n")
        sb.append("! =========================================================\n")
        sb.append("configure terminal\n")
        sb.append("interface $parentInterface\n")
        sb.append(" no shutdown\n")
        sb.append("!\n")

        results.forEachIndexed { idx, s ->
            val vlanId = (idx + 1) * 10
            val mask = prefixToMaskIPv4(s.prefix)
            sb.append("interface $parentInterface.$vlanId\n")
            sb.append(" description ${s.name} (/${s.prefix} - ${s.hostsAvailable} hosts)\n")
            sb.append(" encapsulation dot1Q $vlanId\n")
            sb.append(" ip address ${s.firstUsable} $mask\n")
            sb.append(" no shutdown\n")
            sb.append("!\n")
        }

        results.filter { it.prefix < 31 }.forEachIndexed { idx, s ->
            val poolName = safePoolSlug(s.name, "POOL_${idx + 1}").uppercase()
            val mask = prefixToMaskIPv4(s.prefix)
            sb.append("ip dhcp excluded-address ${s.firstUsable}\n")
            sb.append("ip dhcp pool $poolName\n")
            sb.append(" network ${s.networkAddress} $mask\n")
            sb.append(" default-router ${s.firstUsable}\n")
            sb.append("!\n")
        }

        sb.append("end\nwrite memory\n")
        return sb.toString()
    }

    fun exportCiscoIosIPv6(
        baseCidr: String,
        results: List<SubnetResultIPv6>,
        parentInterface: String = "GigabitEthernet0/0"
    ): String {
        val sb = StringBuilder()
        sb.append("! =========================================================\n")
        sb.append("! Cisco IOS IPv6 Dual-Subinterface Config — Red Base $baseCidr\n")
        sb.append("! =========================================================\n")
        sb.append("configure terminal\n")
        sb.append("ipv6 unicast-routing\n")
        sb.append("interface $parentInterface\n")
        sb.append(" no shutdown\n")
        sb.append("!\n")

        results.forEachIndexed { idx, s ->
            val vlanId = (idx + 1) * 10
            sb.append("interface $parentInterface.$vlanId\n")
            sb.append(" description ${s.name} (/${s.prefix} · ${s.assignmentType})\n")
            sb.append(" encapsulation dot1Q $vlanId\n")
            sb.append(" ipv6 address ${s.firstUsableReference}/${s.prefix}\n")
            sb.append(" no shutdown\n")
            sb.append("!\n")
        }

        sb.append("end\n")
        return sb.toString()
    }

    fun exportCsvIPv4(results: List<SubnetResultIPv4>): String {
        val sb = StringBuilder("Subred,Prefijo,Mascara,Wildcard,Red,Primera_Usable,Ultima_Usable,Broadcast,Hosts_Req,Hosts_Disp\n")
        results.forEach { s ->
            val escapedName = s.name.replace("\"", "\"\"")
            sb.append("\"$escapedName\",/${s.prefix},${prefixToMaskIPv4(s.prefix)},${prefixToWildcardIPv4(s.prefix)},${s.networkAddress},${s.firstUsable},${s.lastUsable},${s.broadcastAddress},${s.hostsRequired},${s.hostsAvailable}\n")
        }
        return sb.toString()
    }

    fun exportMarkdownIPv4(baseCidr: String, results: List<SubnetResultIPv4>): String {
        val sb = StringBuilder("# Plan de Direccionamiento VLSM IPv4 (`$baseCidr`)\n\n")
        sb.append("| Subred | Prefijo | Máscara | Red | Rango Usable | Broadcast | Req / Disp |\n")
        sb.append("| :--- | :---: | :--- | :--- | :--- | :--- | :---: |\n")
        results.forEach { s ->
            sb.append("| ${s.name} | `/${s.prefix}` | `${prefixToMaskIPv4(s.prefix)}` | `${s.networkAddress}` | `${s.firstUsable} – ${s.lastUsable}` | `${s.broadcastAddress}` | ${s.hostsRequired} / ${s.hostsAvailable} |\n")
        }
        return sb.toString()
    }

    fun exportMarkdownIPv6(baseCidr: String, results: List<SubnetResultIPv6>): String {
        val sb = StringBuilder("# Plan de Direccionamiento VLSM IPv6 (`$baseCidr`)\n\n")
        sb.append("| Subred | Prefijo | Red Base | Primera Ref. | Última Ref. | Tipo |\n")
        sb.append("| :--- | :---: | :--- | :--- | :--- | :--- |\n")
        results.forEach { s ->
            sb.append("| ${s.name} | `/${s.prefix}` | `${s.networkAddress}` | `${s.firstUsableReference}` | `${s.lastAddressReference}` | ${s.assignmentType} |\n")
        }
        return sb.toString()
    }
}
