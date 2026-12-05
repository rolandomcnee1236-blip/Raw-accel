package com.example.data

import com.example.model.AccelMode
import com.example.model.CapMode
import com.example.model.LutPoint
import com.example.model.RawAccelProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Bidirectional JSON serializer compatible with PC Raw Accel settings.json schema
 * as well as internal DataStore profile persistence.
 */
object RawAccelJsonSerializer {

    fun toPcSettingsJson(profile: RawAccelProfile): String {
        val root = JSONObject()
        root.put("version", "1.6.1")
        root.put("defaultDeviceConfig", JSONObject().apply {
            put("dpi", profile.dpi)
            put("pollingRate", profile.pollingRateHz)
        })
        val profilesArray = JSONArray()
        profilesArray.put(profileToJsonObject(profile))
        root.put("profiles", profilesArray)
        return root.toString(2)
    }

    fun profileToJsonObject(profile: RawAccelProfile): JSONObject {
        return JSONObject().apply {
            put("id", profile.id)
            put("name", profile.name)
            put("description", profile.description)
            put("Sensitivity multiplier", profile.sensitivityMultiplier)
            put("Y/X ratio", profile.yxRatio)
            put("Rotation", profile.rotationDegrees)
            put("DPI", profile.dpi)
            put("Polling rate", profile.pollingRateHz)
            put("Acceleration parameters", JSONObject().apply {
                put("AccelMode", profile.mode.jsonKey)
                put("Gain", profile.gainEnabled)
                put("Input offset", profile.inputOffset)
                put("Acceleration", profile.acceleration)
                put("Power", profile.power)
                put("Decay rate", profile.decayRate)
                put("Limit", profile.limit)
                put("Motivity", profile.motivity)
                put("Growth rate", profile.growthRate)
                put("Midpoint", profile.midpoint)
                put("Output", profile.jumpOutput)
                put("Threshold", profile.jumpThreshold)
                put("Smoothness", profile.jumpSmoothness)
                put("Scale", profile.powerScale)
                put("Exponent", profile.powerExponent)
                put("Output offset", profile.powerOutputOffset)
                put("Cap mode", profile.capMode.jsonKey)
                put("Cap", profile.capValue)
                put("Data", JSONArray().apply {
                    profile.lutPoints.sortedBy { it.x }.forEach { pt ->
                        put(JSONObject().apply {
                            put("x", pt.x)
                            put("y", pt.y)
                        })
                    }
                })
            })
        }
    }

    fun parseProfileFromPcJson(jsonText: String): Result<RawAccelProfile> {
        return runCatching {
            val root = JSONObject(jsonText)
            val profileObj = when {
                root.has("profiles") -> {
                    val arr = root.getJSONArray("profiles")
                    require(arr.length() > 0) { "No profiles found in settings.json" }
                    arr.getJSONObject(0)
                }
                else -> root
            }
            val defaultDpi = root.optJSONObject("defaultDeviceConfig")?.optInt("dpi", 800) ?: 800
            val defaultPolling = root.optJSONObject("defaultDeviceConfig")?.optInt("pollingRate", 1000) ?: 1000
            jsonObjectToProfile(profileObj, defaultDpi, defaultPolling)
        }
    }

    fun jsonObjectToProfile(
        obj: JSONObject,
        fallbackDpi: Int = 800,
        fallbackPolling: Int = 1000
    ): RawAccelProfile {
        val accelObj = obj.optJSONObject("Acceleration parameters")
            ?: obj.optJSONObject("accelParams")
            ?: obj

        val modeStr = accelObj.optString("AccelMode", accelObj.optString("mode", "natural")).lowercase()
        val mode = when {
            modeStr.contains("off") || modeStr.contains("none") -> AccelMode.OFF
            modeStr.contains("linear") -> AccelMode.LINEAR
            modeStr.contains("classic") -> AccelMode.CLASSIC
            modeStr.contains("natural") -> AccelMode.NATURAL
            modeStr.contains("motivity") -> AccelMode.MOTIVITY
            modeStr.contains("jump") -> AccelMode.JUMP
            modeStr.contains("power") -> AccelMode.POWER
            modeStr.contains("lut") || modeStr.contains("lookup") -> AccelMode.LUT
            else -> AccelMode.NATURAL
        }

        val capModeStr = accelObj.optString("Cap mode", accelObj.optString("capMode", "output")).lowercase()
        val capMode = when {
            capModeStr.contains("input") -> CapMode.INPUT
            capModeStr.contains("none") -> CapMode.NONE
            else -> CapMode.OUTPUT
        }

        val lutList = mutableListOf<LutPoint>()
        val dataArr = accelObj.optJSONArray("Data") ?: accelObj.optJSONArray("lutPoints")
        if (dataArr != null) {
            for (i in 0 until dataArr.length()) {
                when (val item = dataArr.get(i)) {
                    is JSONObject -> {
                        lutList.add(LutPoint(item.optDouble("x", 0.0), item.optDouble("y", 1.0)))
                    }
                    is JSONArray -> if (item.length() >= 2) {
                        lutList.add(LutPoint(item.optDouble(0, 0.0), item.optDouble(1, 1.0)))
                    }
                    is String -> {
                        val parts = item.split(";", ",", " ").mapNotNull { it.trim().toDoubleOrNull() }
                        if (parts.size >= 2) lutList.add(LutPoint(parts[0], parts[1]))
                    }
                }
            }
        }
        val finalLut = if (lutList.size >= 2) lutList.sortedBy { it.x } else RawAccelProfile().lutPoints

        val capValue = when {
            accelObj.has("Cap") -> accelObj.optDouble("Cap", 2.5)
            accelObj.has("Cap: Output") -> accelObj.optDouble("Cap: Output", 2.5)
            else -> 2.5
        }

        return RawAccelProfile(
            id = obj.optString("id", "").ifBlank { "imported_${UUID.randomUUID().toString().take(8)}" },
            name = obj.optString("name", "Imported PC Profile").ifBlank { "Imported PC Profile" },
            description = obj.optString("description", "Imported from Raw Accel settings.json"),
            mode = mode,
            gainEnabled = accelObj.optBoolean("Gain", true),
            inputOffset = accelObj.optDouble("Input offset", 0.0),
            acceleration = accelObj.optDouble("Acceleration", 0.035),
            power = accelObj.optDouble("Power", 2.0),
            decayRate = accelObj.optDouble("Decay rate", 0.08),
            limit = accelObj.optDouble("Limit", 2.2),
            motivity = accelObj.optDouble("Motivity", 1.85),
            growthRate = accelObj.optDouble("Growth rate", 1.15),
            midpoint = accelObj.optDouble("Midpoint", 14.0),
            jumpOutput = accelObj.optDouble("Output", 1.8),
            jumpThreshold = accelObj.optDouble("Threshold", accelObj.optDouble("Midpoint", 16.0)),
            jumpSmoothness = accelObj.optDouble("Smoothness", 0.45),
            powerScale = accelObj.optDouble("Scale", 0.045),
            powerExponent = accelObj.optDouble("Exponent", 0.7),
            powerOutputOffset = accelObj.optDouble("Output offset", 1.0),
            capMode = capMode,
            capValue = capValue,
            sensitivityMultiplier = obj.optDouble("Sensitivity multiplier", 1.0),
            yxRatio = obj.optDouble("Y/X ratio", 1.0),
            rotationDegrees = obj.optDouble("Rotation", 0.0),
            dpi = obj.optInt("DPI", fallbackDpi),
            pollingRateHz = obj.optInt("Polling rate", fallbackPolling),
            lutPoints = finalLut
        )
    }

    fun encodeProfileList(profiles: List<RawAccelProfile>): String {
        val arr = JSONArray()
        profiles.forEach { arr.put(profileToJsonObject(it)) }
        return arr.toString()
    }

    fun decodeProfileList(raw: String): List<RawAccelProfile> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(jsonObjectToProfile(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }
}
