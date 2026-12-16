package com.nexusbattle

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket
import kotlin.concurrent.thread

class OnlineClient {

    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null

    @Volatile
    var connected = false
        private set

    fun connect(host: String, port: Int, onResult: (Boolean) -> Unit) {
        thread {
            try {
                socket = Socket(host, port)
                writer = BufferedWriter(
                    OutputStreamWriter(socket!!.getOutputStream())
                )
                reader = BufferedReader(
                    InputStreamReader(socket!!.getInputStream())
                )

                connected = true
                onResult(true)

                while (connected) {
                    val message = reader?.readLine() ?: break
                    onMessage?.invoke(message)
                }
            } catch (e: Exception) {
                connected = false
                onResult(false)
            } finally {
                disconnect()
            }
        }
    }

    var onMessage: ((String) -> Unit)? = null

    fun send(message: String) {
        thread {
            try {
                writer?.apply {
                    write(message)
                    newLine()
                    flush()
                }
            } catch (_: Exception) {
                disconnect()
            }
        }
    }

    fun disconnect() {
        connected = false

        try {
            reader?.close()
            writer?.close()
            socket?.close()
        } catch (_: Exception) {
        }

        reader = null
        writer = null
        socket = null
    }
}
