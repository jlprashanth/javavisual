package com.javavisual.web

import kotlinx.serialization.json.JsonPrimitive
import org.teavm.jso.JSFunctor
import org.teavm.jso.JSObject

@JSFunctor
fun interface Answer : JSObject {
    fun send(json: String)
}

/**
 * Every exported function does its work in a Thread (an interpreter that waits for a coroutine
 * may only do so on a TeaVM thread) and answers through the callback. A failure is answered as
 * {"error": "..."}: nothing is thrown into the page.
 */
internal fun inThread(answer: Answer, work: () -> String) {
    Thread {
        val json = try {
            work()
        } catch (e: Throwable) {
            "{\"error\":" + JsonPrimitive(e.toString()) + "}"
        }
        answer.send(json)
    }.start()
}
