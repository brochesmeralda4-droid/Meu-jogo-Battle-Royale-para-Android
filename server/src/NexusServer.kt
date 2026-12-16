import java.net.ServerSocket
import java.net.Socket
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

data class PlayerState(
    val id: String,
    @Volatile var name: String,
    @Volatile var x: Float = 0f,
    @Volatile var z: Float = 0f,
    @Volatile var yaw: Float = 0f
)

class NexusServer(private val port: Int) {

    private val players = ConcurrentHashMap<String, PlayerState>()
    private val clients = ConcurrentHashMap<String, BufferedWriter>()

    fun start() {
        ServerSocket(port).use { server ->
            println("NEXUS BATTLE ativo na porta $port")

            thread(isDaemon = true) {
                while (true) {
                    Thread.sleep(100)
                    broadcastSnapshot()
                }
            }

            while (true) {
                val socket = server.accept()
                thread {
                    handle(socket)
                }
            }
        }
    }

    private fun handle(socket: Socket) {
        val id = "${System.currentTimeMillis()}-${socket.port}"

        try {
            socket.use { client ->
                client.tcpNoDelay = true

                val reader = BufferedReader(
                    InputStreamReader(client.getInputStream(), Charsets.UTF_8)
                )

                val writer = BufferedWriter(
                    OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8)
                )

                clients[id] = writer

                writer.write("WELCOME|$id")
                writer.newLine()
                writer.flush()

                while (true) {
                    val line = reader.readLine() ?: break
                    val parts = line.split('|')

                    when (parts.firstOrNull()) {
                        "JOIN" -> {
                            val name = parts.getOrNull(1)
                                ?.filter { it.isLetterOrDigit() || it == '_' }
                                ?.take(18)
                                ?.ifBlank { "PLAYER" }
                                ?: "PLAYER"

                            players[id] = PlayerState(id, name)

                            writer.write("JOINED|$id")
                            writer.newLine()
                            writer.flush()
                        }

                        "MOVE" -> {
                            val player = players[id] ?: continue

                            player.x = (
                                parts.getOrNull(1)?.toFloatOrNull()
                                    ?: player.x
                            ).coerceIn(-34f, 34f)

                            player.z = (
                                parts.getOrNull(2)?.toFloatOrNull()
                                    ?: player.z
                            ).coerceIn(-34f, 34f)

                            player.yaw = (
                                parts.getOrNull(3)?.toFloatOrNull()
                                    ?: player.yaw
                            ).coerceIn(-6.3f, 6.3f)
                        }

                        "PING" -> {
                            writer.write("PONG")
                            writer.newLine()
                            writer.flush()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            println("Conexão encerrada: ${e.message}")
        } finally {
            clients.remove(id)
            players.remove(id)
            broadcastSnapshot()
        }
    }

    private fun broadcastSnapshot() {
        val payload = players.values.joinToString(";") {
            "${it.id},${it.name},${it.x},${it.z},${it.yaw}"
        }

        val message = "SNAP|$payload"

        clients.entries.toList().forEach { (id, writer) ->
            try {
                synchronized(writer) {
                    writer.write(message)
                    writer.newLine()
                    writer.flush()
                }
            } catch (_: Exception) {
                clients.remove(id)
            }
        }
    }
}

fun main(args: Array<String>) {
    val port = args.firstOrNull()
        ?.toIntOrNull()
        ?.coerceIn(1024, 65535)
        ?: 7777

    NexusServer(port).start()
}
