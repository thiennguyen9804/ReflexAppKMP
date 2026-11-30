package org.example.reflexarchkmp.core.introspection

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class IntrospectionAction(
    val name: String,
    val schema: Map<String, String>? = null,
) {
    fun toJson(): JsonObject = buildJsonObject {
        put("name", name)
        if (schema == null) {
            put("schema", JsonNull)
        } else {
            put("schema", buildJsonObject {
                schema.forEach { (k, v) -> put(k, v) }
            })
        }
    }
}

data class IntrospectionNodeData(
    val name: String,
    val state: JsonObject,
    val actions: List<IntrospectionAction>,
) {
    fun toJson(): JsonObject = buildJsonObject {
        put("name", name)
        put("state", state)
        put("actions", buildJsonArray {
            actions.forEach { add(it.toJson()) }
        })
    }
}

interface Introspectable {
    fun introspect(): IntrospectionNodeData
    fun dispatch(action: String, payload: JsonObject?): Boolean
}

object BridgeCodec {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun ok(node: IntrospectionNodeData): String = buildJsonObject {
        put("status", "ok")
        put("focusedNode", node.toJson())
    }.toString()

    fun error(message: String): String = buildJsonObject {
        put("status", "error")
        put("error", message)
    }.toString()
}
