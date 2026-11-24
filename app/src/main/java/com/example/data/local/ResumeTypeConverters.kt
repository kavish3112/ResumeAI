package com.example.data.local

import androidx.room.TypeConverter
import org.json.JSONArray

class ResumeTypeConverters {

    @TypeConverter
    fun fromStringList(values: List<String>?): String {
        if (values.isNullOrEmpty()) return "[]"
        val arr = JSONArray()
        values.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
