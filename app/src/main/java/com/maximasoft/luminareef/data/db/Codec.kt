package com.maximasoft.luminareef.data.db

import com.maximasoft.luminareef.domain.model.Aquarium
import com.maximasoft.luminareef.domain.model.PlacedDecor
import com.maximasoft.luminareef.domain.model.SoundMix
import com.maximasoft.luminareef.domain.model.TankFish
import org.json.JSONArray
import org.json.JSONObject

/** Small, dependency-free JSON mapping between Room rows and domain models. */
object Codec {

    fun toEntity(a: Aquarium) = AquariumEntity(
        id = a.id,
        name = a.name,
        substrateId = a.substrateId,
        waterId = a.waterId,
        fishJson = JSONArray().apply {
            a.fish.forEach { f ->
                put(JSONObject().put("u", f.uid).put("s", f.speciesId).put("seed", f.seed).put("n", f.name))
            }
        }.toString(),
        decorJson = JSONArray().apply {
            a.decor.forEach { d ->
                put(
                    JSONObject().put("u", d.uid).put("k", d.kindId).put("x", d.x.toDouble()).put("y", d.y.toDouble())
                        .put("s", d.scale.toDouble()).put("f", d.flip).put("z", d.z.toDouble())
                )
            }
        }.toString(),
        createdAt = a.createdAt,
        updatedAt = a.updatedAt,
        thumbPath = a.thumbPath,
    )

    fun toModel(e: AquariumEntity): Aquarium {
        val fish = runCatching {
            val arr = JSONArray(e.fishJson)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TankFish(o.getLong("u"), o.getString("s"), o.optInt("seed", i * 31), o.optString("n", ""))
            }
        }.getOrDefault(emptyList())
        val decor = runCatching {
            val arr = JSONArray(e.decorJson)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PlacedDecor(
                    o.getLong("u"), o.getString("k"), o.getDouble("x").toFloat(), o.getDouble("y").toFloat(),
                    o.optDouble("s", 1.0).toFloat(), o.optBoolean("f", false), o.optDouble("z", 0.5).toFloat()
                )
            }
        }.getOrDefault(emptyList())
        return Aquarium(e.id, e.name, e.substrateId, e.waterId, fish, decor, e.createdAt, e.updatedAt, e.thumbPath)
    }

    fun mixToEntity(m: SoundMix) = MixEntity(
        id = m.id,
        name = m.name,
        layersJson = layersToJson(m.layers),
        createdAt = System.currentTimeMillis(),
    )

    fun mixToModel(e: MixEntity) = SoundMix(e.id, e.name, layersFromJson(e.layersJson))

    fun layersToJson(layers: Map<String, Float>): String =
        JSONObject().apply { layers.forEach { (k, v) -> put(k, v.toDouble()) } }.toString()

    fun layersFromJson(s: String): Map<String, Float> = runCatching {
        val o = JSONObject(s)
        o.keys().asSequence().associateWith { o.getDouble(it).toFloat() }
    }.getOrDefault(emptyMap())
}
