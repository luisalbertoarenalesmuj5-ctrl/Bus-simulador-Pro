package com.example.data.repository

import android.content.Context
import com.example.data.model.BusSpec
import com.example.data.model.BusesConfigWrapper
import com.example.data.model.CityDef
import com.example.data.model.ContinentStage
import com.example.data.model.MissionsConfigWrapper
import com.example.data.model.RouteContract
import com.example.data.model.WorldConfigWrapper
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class ConfigRepository(private val context: Context) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val buses: List<BusSpec> by lazy {
        loadJson("data/buses_config.json", BusesConfigWrapper::class.java)?.buses
            ?: emptyList()
    }

    private val worldConfig: WorldConfigWrapper by lazy {
        loadJson("data/world_config.json", WorldConfigWrapper::class.java)
            ?: WorldConfigWrapper(emptyList(), emptyList())
    }

    val stages: List<ContinentStage> get() = worldConfig.stages
    val cities: List<CityDef> get() = worldConfig.cities

    val missions: List<RouteContract> by lazy {
        loadJson("data/missions_config.json", MissionsConfigWrapper::class.java)?.missions
            ?: emptyList()
    }

    fun getBus(id: String): BusSpec = buses.firstOrNull { it.id == id } ?: buses.first()
    fun getCity(id: String): CityDef = cities.firstOrNull { it.id == id } ?: cities.first()

    private fun <T> loadJson(assetPath: String, clazz: Class<T>): T? {
        return try {
            val raw = context.assets.open(assetPath).bufferedReader().use { it.readText() }
            moshi.adapter(clazz).fromJson(raw)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
