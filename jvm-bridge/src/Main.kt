package org.example.reflexarchkmp.bridge

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.example.reflexarchkmp.core.introspection.BridgeCodec
import org.example.reflexarchkmp.core.navigation.AppNavigator
import org.example.reflexarchkmp.core.repository.InMemoryNoteRepository

fun main() {
    val repository = InMemoryNoteRepository()
    val navigator = AppNavigator(repository)

    val reader = System.`in`.bufferedReader()
    while (true) {
        val line = reader.readLine() ?: break
        val trimmed = line.trim()
        if (trimmed.isEmpty()) continue

        val response = try {
            val request = BridgeCodec.json.parseToJsonElement(trimmed).jsonObject
            val cmd = request["cmd"]?.jsonPrimitive?.content
            when (cmd) {
                "ls" -> BridgeCodec.ok(navigator.introspect())
                "do" -> {
                    val action = request["action"]?.jsonPrimitive?.content
                    if (action == null) {
                        BridgeCodec.error("Missing 'action' field for 'do' command")
                    } else {
                        val payload: JsonObject? = request["payload"]?.let {
                            it as? JsonObject
                        }
                        val handled = navigator.dispatch(action, payload)
                        if (handled) {
                            BridgeCodec.ok(navigator.introspect())
                        } else {
                            BridgeCodec.error("Unknown or invalid action '$action'")
                        }
                    }
                }
                else -> BridgeCodec.error("Unknown command '$cmd'")
            }
        } catch (e: Exception) {
            BridgeCodec.error(e.message ?: "Invalid request")
        }

        println(response)
        System.out.flush()
    }
}
