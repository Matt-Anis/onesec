package com.mattanis.onesec.core.data

import com.mattanis.onesec.core.model.GuardedAppConfig
import com.mattanis.onesec.core.model.PauseConfigResolver

internal object GuardedAppCodec {
    private const val DELIMITER = "|"

    fun encode(configs: Map<String, GuardedAppConfig>): Set<String> =
        configs.values
            .filter { it.packageName.isNotBlank() && (it.enabled || it.customDelaySeconds != null) }
            .map { config ->
                val enabledFlag = if (config.enabled) "1" else "0"
                val delayPart = config.customDelaySeconds
                    ?.let { PauseConfigResolver.clampDelaySeconds(it).toString() }
                    .orEmpty()
                "${config.packageName}$DELIMITER$enabledFlag$DELIMITER$delayPart"
            }
            .toSet()

    fun decode(entries: Set<String>): Map<String, GuardedAppConfig> {
        if (entries.isEmpty()) return emptyMap()
        val result = LinkedHashMap<String, GuardedAppConfig>(entries.size)
        for (raw in entries) {
            val parts = raw.split(DELIMITER)
            if (parts.size < 2) continue
            val packageName = parts[0].trim()
            if (packageName.isEmpty()) continue
            val enabled = parts[1] == "1"
            val customDelay = parts.getOrNull(2)
                ?.takeIf { it.isNotBlank() }
                ?.toIntOrNull()
                ?.let { PauseConfigResolver.clampDelaySeconds(it) }
            result[packageName] = GuardedAppConfig(
                packageName = packageName,
                enabled = enabled,
                customDelaySeconds = customDelay,
            )
        }
        return result
    }
}
