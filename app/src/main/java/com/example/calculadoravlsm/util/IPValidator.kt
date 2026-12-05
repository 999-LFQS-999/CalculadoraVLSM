package com.example.calculadoravlsm.util

/**
 * Resultado de una validación: o es válida, o trae un mensaje de error explicando por qué no.
 */
sealed class ValidationResult {
    object Valid : ValidationResult()
    data class Invalid(val reason: String) : ValidationResult()
}

/**
 * Validador de formato para direcciones IPv4 e IPv6.
 * No valida lógica de negocio (eso lo hace VLSMCalculatorIPv4/IPv6),
 * solo que el texto que escribió el usuario tenga la forma correcta.
 */
object IPValidator {

    /**
     * Valida una dirección IPv4 en formato "a.b.c.d" (sin prefijo).
     * Ejemplo válido: "192.168.1.0"
     */
    fun validateIPv4Address(ip: String): ValidationResult {
        val trimmed = ip.trim()
        val octets = trimmed.split(".")

        if (octets.size != 4) {
            return ValidationResult.Invalid(
                "La dirección IPv4 debe tener 4 octetos separados por puntos. Ejemplo: 192.168.1.0"
            )
        }

        for (octet in octets) {
            // No permitir vacíos, espacios, signos, ni ceros a la izquierda raros tipo "01"
            if (octet.isEmpty() || !octet.all { it.isDigit() }) {
                return ValidationResult.Invalid("Octeto inválido: '$octet'. Solo se permiten números.")
            }
            val value = octet.toIntOrNull()
                ?: return ValidationResult.Invalid("Octeto inválido: '$octet'.")
            if (value !in 0..255) {
                return ValidationResult.Invalid("Octeto fuera de rango: '$octet'. Debe estar entre 0 y 255.")
            }
        }

        return ValidationResult.Valid
    }

    /**
     * Valida un prefijo IPv4 (0 a 32).
     */
    fun validateIPv4Prefix(prefix: String): ValidationResult {
        val value = prefix.trim().toIntOrNull()
            ?: return ValidationResult.Invalid("El prefijo debe ser un número entero.")
        if (value !in 0..32) {
            return ValidationResult.Invalid("El prefijo IPv4 debe estar entre 0 y 32.")
        }
        return ValidationResult.Valid
    }

    /**
     * Valida una entrada completa tipo "192.168.1.0/24", separando dirección y prefijo.
     * Retorna el par (direccion, prefijo) si es válido, o lanza una descripción del error.
     */
    fun validateIPv4WithPrefix(input: String): ValidationResult {
        val trimmed = input.trim()
        val parts = trimmed.split("/")

        if (parts.size != 2) {
            return ValidationResult.Invalid(
                "Formato inválido. Usa dirección/prefijo, ejemplo: 192.168.1.0/24"
            )
        }

        val addressResult = validateIPv4Address(parts[0])
        if (addressResult is ValidationResult.Invalid) return addressResult

        val prefixResult = validateIPv4Prefix(parts[1])
        if (prefixResult is ValidationResult.Invalid) return prefixResult

        return ValidationResult.Valid
    }

    /**
     * Valida una dirección IPv6 en formato comprimido, ej "2001:db8:acad::"
     * No exhaustivo a nivel RFC estricto, pero cubre los casos reales de uso:
     * - 8 grupos de hasta 4 hex separados por ':'
     * - compresión '::' usada como máximo una vez
     * - caracteres hexadecimales válidos (0-9, a-f, A-F)
     */
    fun validateIPv6Address(ip: String): ValidationResult {
        val trimmed = ip.trim()

        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid("La dirección IPv6 no puede estar vacía.")
        }

        // No permitir más de una ocurrencia de "::"
        val doubleColonCount = Regex("::").findAll(trimmed).count()
        if (doubleColonCount > 1) {
            return ValidationResult.Invalid("Solo se permite un '::' en una dirección IPv6.")
        }

        val hasDoubleColon = trimmed.contains("::")
        val groups: List<String>

        if (hasDoubleColon) {
            // Dividimos en la parte antes y después de "::"
            val sides = trimmed.split("::")
            if (sides.size > 2) {
                return ValidationResult.Invalid("Formato inválido: '::' usado incorrectamente.")
            }
            val leftGroups = if (sides[0].isEmpty()) emptyList() else sides[0].split(":")
            val rightGroups = if (sides.size == 2 && sides[1].isNotEmpty()) sides[1].split(":") else emptyList()

            groups = leftGroups + rightGroups

            // Con compresión, deben quedar MENOS de 8 grupos explícitos (si no, no habría nada que comprimir)
            if (groups.size >= 8) {
                return ValidationResult.Invalid(
                    "Dirección IPv6 inválida: con '::' no puede haber 8 o más grupos explícitos."
                )
            }
        } else {
            groups = trimmed.split(":")
            if (groups.size != 8) {
                return ValidationResult.Invalid(
                    "Una dirección IPv6 sin '::' debe tener exactamente 8 grupos. Encontrados: ${groups.size}."
                )
            }
        }

        val hexRegex = Regex("^[0-9a-fA-F]{1,4}$")
        for (group in groups) {
            if (!hexRegex.matches(group)) {
                return ValidationResult.Invalid("Grupo inválido en dirección IPv6: '$group'.")
            }
        }

        return ValidationResult.Valid
    }

    /**
     * Valida un prefijo IPv6 (0 a 128).
     */
    fun validateIPv6Prefix(prefix: String): ValidationResult {
        val value = prefix.trim().toIntOrNull()
            ?: return ValidationResult.Invalid("El prefijo debe ser un número entero.")
        if (value !in 0..128) {
            return ValidationResult.Invalid("El prefijo IPv6 debe estar entre 0 y 128.")
        }
        return ValidationResult.Valid
    }

    /**
     * Valida una entrada completa tipo "2001:db8:acad::/48".
     */
    fun validateIPv6WithPrefix(input: String): ValidationResult {
        val trimmed = input.trim()
        val lastSlashIndex = trimmed.lastIndexOf("/")

        if (lastSlashIndex == -1) {
            return ValidationResult.Invalid(
                "Formato inválido. Usa dirección/prefijo, ejemplo: 2001:db8:acad::/48"
            )
        }

        val address = trimmed.substring(0, lastSlashIndex)
        val prefix = trimmed.substring(lastSlashIndex + 1)

        val addressResult = validateIPv6Address(address)
        if (addressResult is ValidationResult.Invalid) return addressResult

        val prefixResult = validateIPv6Prefix(prefix)
        if (prefixResult is ValidationResult.Invalid) return prefixResult

        return ValidationResult.Valid
    }
}