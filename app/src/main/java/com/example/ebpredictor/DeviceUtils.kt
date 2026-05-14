package com.example.ebpredictor

object DeviceUtils {

    data class Device(
        val name: String,
        val watts: Int,
        val quantity: Int,
        val hoursPerDay: Double
    ) {
        /** Monthly kWh consumption */
        val monthlyKwh: Double
            get() = (watts * quantity * hoursPerDay * 30.0) / 1000.0
    }

    /** Preset appliances shown in the form */
    data class Preset(
        val id: String,
        val displayName: String,
        val watts: Int,
        val defaultHours: Double
    )

    val PRESETS = listOf(
        Preset("ac",        "AC (1.5 ton)",        1500, 8.0),
        Preset("fan",       "Ceiling fan",           75, 16.0),
        Preset("tv",        "LED TV (40\")",          80,  6.0),
        Preset("tubelight", "Tubelight / LED",        20,  8.0),
        Preset("fridge",    "Refrigerator",          150, 24.0),
        Preset("wm",        "Washing machine",       500,  1.0),
        Preset("geyser",    "Water heater",         2000,  0.5),
        Preset("laptop",    "Laptop / PC",            65,  6.0),
        Preset("motor",     "Water pump",            750,  1.0),
        Preset("microwave", "Microwave",            1200,  0.5)
    )

    /**
     * Calculates total monthly units (kWh) from a list of devices.
     * Returns at least 1 to avoid zero-unit edge cases.
     */
    fun calculateTotalUnits(devices: List<Device>): Int {
        val total = devices.sumOf { it.monthlyKwh }
        return maxOf(total.toInt(), 1)
    }

    /**
     * Parse a quick-entry string like "ac,2,8;fan,4,16;tv,1,6"
     * Format: deviceName,quantity,hoursPerDay separated by semicolons
     * Falls back to 1 qty / 1 hr if missing.
     */
    fun parseDevices(input: String): List<Device> {
        return input.split(";")
            .mapNotNull { line ->
                val parts = line.trim().split(",")
                if (parts.isEmpty() || parts[0].isBlank()) return@mapNotNull null
                val name = parts[0].trim()
                val qty = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 1
                val hrs = parts.getOrNull(2)?.trim()?.toDoubleOrNull() ?: 1.0
                val watts = matchWatts(name)
                Device(name, watts, qty, hrs)
            }
    }

    private fun matchWatts(name: String): Int {
        val lower = name.lowercase()
        return when {
            lower.contains("ac")         -> 1500
            lower.contains("fan")        -> 75
            lower.contains("tv")         -> 80
            lower.contains("tube") ||
                    lower.contains("light") ||
                    lower.contains("led")        -> 20
            lower.contains("fridge") ||
                    lower.contains("refriger")   -> 150
            lower.contains("wash")       -> 500
            lower.contains("geyser") ||
                    lower.contains("heater")     -> 2000
            lower.contains("laptop") ||
                    lower.contains("pc")         -> 65
            lower.contains("motor") ||
                    lower.contains("pump")       -> 750
            lower.contains("micro")      -> 1200
            else                         -> 100
        }
    }
}
