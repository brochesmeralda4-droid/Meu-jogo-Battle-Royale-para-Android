package com.nexusbattle

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class NexusRenderer : GLSurfaceView.Renderer {

    @Volatile private var moveX = 0f
    @Volatile private var moveY = 0f
    @Volatile private var look = 0f

    @Volatile var health = 100
        private set
    @Volatile var ammo = 30
        private set
    @Volatile var armor = 0
        private set
    @Volatile var targetsRemaining = 4
        private set
    @Volatile var matchStarted = false
        private set
    @Volatile var matchFinished = false
        private set
    @Volatile var inventoryOpen = false
        private set
    @Volatile var matchMessage = "ESCOLHA UM MODO"
        private set
    @Volatile var ammoPacks = 1
        private set
    @Volatile var medkits = 1
        private set
    @Volatile var graphicsQuality = "LEVE"
        private set
    @Volatile var selectedMode = "SOLO"
        private set
    @Volatile var selectedWeapon = "RIFLE"
        private set
    @Volatile var selectedCharacter = "NOVA"
        private set
    @Volatile var zoneSeconds = 180
        private set
    @Volatile var zoneRadius = 24f
        private set
    @Volatile var dropPhase = "AVIÃO"
        private set
    @Volatile var dropSeconds = 5
        private set
    @Volatile var mapArea = "VALE CENTRAL"
        private set
    @Volatile var doorOpen = false
        private set
    @Volatile var nearDoor = false
        private set
    @Volatile var playerMapX = 0f
        private set
    @Volatile var playerMapZ = 0f
        private set
    @Volatile var totalKills = 0
        private set
    @Volatile var totalWins = 0
        private set
    @Volatile var totalMatches = 0
        private set
    @Volatile var totalLosses = 0
        private set
    @Volatile var matchKills = 0
        private set

    private var ticks = 0
    private var yaw = 0f
    private var playerX = 0f
    private var playerZ = 0f
    private var playerY = 0f
    private var jumpVelocity = 0f
    private var grounded = true
    private var fireRequested = false
    private var reloadRequested = false
    private var jumpRequested = false
    private var reloadTicks = 0
    private var fireCooldown = 0
    private var zoneDamageTicks = 0
    private var resultCounted = false

    private data class Bot(
        var x: Float,
        var z: Float,
        var hp: Int = 4,
        var active: Boolean = true
    )

    private data class Shot(
        var x: Float,
        var z: Float,
        val vx: Float,
        val vz: Float,
        var life: Int = 90
    )

    private data class Pickup(
        val x: Float,
        val z: Float,
        val type: Int,
        var active: Boolean = true
    )

    private val bots = mutableListOf<Bot>()
    private val shots = mutableListOf<Shot>()
    private val pickups = mutableListOf<Pickup>()

    private val weaponNames = listOf(
        "PISTOLA", "RIFLE", "PRECISAO", "SMG", "ESCOPETA"
    )

    private val magazines = listOf(12, 30, 5, 40, 8)
    private var weaponIndex = 1

    private var program = 0
    private var positionHandle = 0
    private var colorHandle = 0
    private var matrixHandle = 0

    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private val vp = FloatArray(16)

    private val cube = makeBuffer(floatArrayOf(
        -0.5f,-0.5f,0.5f, 0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f,
        -0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f, -0.5f,0.5f,0.5f,

        0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f,
        0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, 0.5f,0.5f,-0.5f,

        -0.5f,-0.5f,-0.5f, -0.5f,-0.5f,0.5f, -0.5f,0.5f,0.5f,
        -0.5f,-0.5f,-0.5f, -0.5f,0.5f,0.5f, -0.5f,0.5f,-0.5f,

        0.5f,-0.5f,0.5f, 0.5f,-0.5f,-0.5f, 0.5f,0.5f,-0.5f,
        0.5f,-0.5f,0.5f, 0.5f,0.5f,-0.5f, 0.5f,0.5f,0.5f,

        -0.5f,0.5f,0.5f, 0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f,
        -0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,-0.5f,

        -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f,
        -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,0.5f
    ))

    init {
        resetMatch()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.48f, 0.70f, 0.82f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        val vertex = """
            uniform mat4 uMvp;
            attribute vec4 aPosition;
            void main() {
                gl_Position = uMvp * aPosition;
            }
        """.trimIndent()

        val fragment = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """.trimIndent()

        program = createProgram(vertex, fragment)
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        colorHandle = GLES20.glGetUniformLocation(program, "uColor")
        matrixHandle = GLES20.glGetUniformLocation(program, "uMvp")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)

        Matrix.perspectiveM(
            projection,
            0,
            62f,
            width.toFloat() / height.coerceAtLeast(1),
            0.1f,
            130f
        )
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(
            GLES20.GL_COLOR_BUFFER_BIT or
                GLES20.GL_DEPTH_BUFFER_BIT
        )

        yaw += look
        look = 0f

        if (matchStarted && !matchFinished) {
            updateGame()
        }

        val distance = 5.8f
        val cameraX = playerX - sin(yaw) * distance
        val cameraZ = playerZ + cos(yaw) * distance

        Matrix.setLookAtM(
            view, 0,
            cameraX, 3.8f + playerY, cameraZ,
            playerX, 0.9f + playerY, playerZ,
            0f, 1f, 0f
        )

        Matrix.multiplyMM(vp, 0, projection, 0, view, 0)

        drawCube(
            0f, -0.55f, 0f,
            80f, 0.2f, 80f,
            0.25f, 0.46f, 0.28f
        )

        drawMap()
        drawPlayer()
        drawBots()
        drawPickups()
        drawShots()
    }

    private fun updateGame() {
        ticks++

        if (dropPhase != "NO CHÃO") {
            dropSeconds = (5 - ticks / 60).coerceAtLeast(0)

            if (ticks >= 300) {
                dropPhase = "NO CHÃO"
                playerY = 0f
                grounded = true
            } else {
                dropPhase = if (ticks < 120) "AVIÃO" else "PARAQUEDAS"
                playerY = (12f - ticks / 25f).coerceAtLeast(0.8f)
            }
        }

        if (jumpRequested && grounded && dropPhase == "NO CHÃO") {
            jumpVelocity = 4.8f
            grounded = false
        }

        jumpRequested = false

        if (!grounded) {
            playerY += jumpVelocity * 0.016f
            jumpVelocity -= 9.8f * 0.016f

            if (playerY <= 0f) {
                playerY = 0f
                jumpVelocity = 0f
                grounded = true
            }
        }

        if (reloadRequested) {
            if (ammo < magazines[weaponIndex] && ammoPacks > 0) {
                reloadTicks = 55
                ammoPacks--
            }
            reloadRequested = false
        }

        if (reloadTicks > 0) {
            reloadTicks--
            if (reloadTicks == 0) {
                ammo = magazines[weaponIndex]
            }
        }

        if (fireCooldown > 0) fireCooldown--

        val forwardX = sin(yaw)
        val forwardZ = -cos(yaw)
        val rightX = cos(yaw)
        val rightZ = sin(yaw)

        val speed = if (dropPhase == "NO CHÃO") 0.085f else 0.01f

        val dx = (rightX * moveX + forwardX * -moveY) * speed
        val dz = (rightZ * moveX + forwardZ * -moveY) * speed

        playerX = (playerX + dx).coerceIn(-34f, 34f)
        playerZ = (playerZ + dz).coerceIn(-34f, 34f)

        playerMapX = playerX
        playerMapZ = playerZ

        nearDoor = sqrt(
            (playerX + 17f) * (playerX + 17f) +
                (playerZ + 13.5f) * (playerZ + 13.5f)
        ) < 3.2f

        mapArea = when {
            playerZ < -10f && playerX < 0f -> "VILA ABANDONADA"
            playerZ < -10f -> "DISTRITO INDUSTRIAL"
            playerZ > 10f && playerX < 0f -> "BASE FLORESTAL"
            playerZ > 10f -> "COLINAS DO LESTE"
            else -> "VALE CENTRAL"
        }

        if (fireRequested && ammo > 0 && fireCooldown == 0 &&
            reloadTicks == 0 && dropPhase == "NO CHÃO") {

            shots.add(
                Shot(
                    playerX,
                    playerZ,
                    sin(yaw) * 0.34f,
                    -cos(yaw) * 0.34f
                )
            )

            ammo--
            fireCooldown = when (weaponIndex) {
                0 -> 24
                2 -> 36
                3 -> 6
                4 -> 30
                else -> 10
            }
        }

        fireRequested = false

        if (ticks % 60 == 0 && zoneSeconds > 0) zoneSeconds--
        if (ticks % 600 == 0 && zoneRadius > 6f) zoneRadius -= 1.5f

        if (playerX * playerX + playerZ * playerZ >
            zoneRadius * zoneRadius) {

            zoneDamageTicks++

            if (zoneDamageTicks >= 60) {
                health = (health - if (armor > 0) 1 else 3).coerceAtLeast(0)
                if (armor > 0) armor--
                zoneDamageTicks = 0
            }
        } else {
            zoneDamageTicks = 0
        }

        updateShots()
        updateBots()
        collectPickups()

        if (health <= 0) {
            matchFinished = true
            matchMessage = "VOCE FOI ELIMINADO"
            countResult(false)
        } else if (targetsRemaining <= 0) {
            matchFinished = true
            matchMessage = "VITORIA!"
            countResult(true)
        }
    }

    private fun drawMap() {
        drawCube(-16f, 0.35f, -15f, 9f, 1.2f, 7f, 0.42f, 0.44f, 0.48f)
        drawCube(17f, 0.25f, -16f, 10f, 0.8f, 8f, 0.48f, 0.40f, 0.28f)
        drawCube(-17f, 0.35f, 16f, 8f, 1.2f, 7f, 0.36f, 0.40f, 0.45f)
        drawCube(17f, 0.3f, 16f, 8f, 1f, 7f, 0.48f, 0.48f, 0.40f)

        drawCube(0f, -0.42f, 0f, 3.2f, 0.12f, 75f, 0.22f, 0.23f, 0.24f)

        drawCube(-17f, 0.04f, -16f, 4.8f, 0.12f, 4.8f, 0.48f, 0.40f, 0.30f)

        drawCube(-19.35f, 1.35f, -16f, 0.22f, 2.7f, 4.8f, 0.55f, 0.48f, 0.39f)
        drawCube(-14.65f, 1.35f, -16f, 0.22f, 2.7f, 4.8f, 0.55f, 0.48f, 0.39f)
        drawCube(-17f, 1.35f, -18.35f, 4.8f, 2.7f, 0.22f, 0.55f, 0.48f, 0.39f)

        if (!doorOpen) {
            drawCube(-17f, 1.05f, -13.65f, 1.25f, 2.1f, 0.12f, 0.30f, 0.18f, 0.12f)
        }

        val treeCount = when (graphicsQuality) {
            "LEVE" -> 6
            "MEDIA" -> 9
            else -> 12
        }

        for (i in 0 until treeCount) {
            val x = (i % 4) * 14f - 21f
            val z = (i / 4) * 20f - 10f
            drawCube(x, 0.5f, z, 0.3f, 1f, 0.3f, 0.34f, 0.22f, 0.12f)
            drawCube(x, 1.25f, z, 1.25f, 1.45f, 1.25f, 0.12f, 0.40f, 0.18f)
        }

        val markers = if (graphicsQuality == "LEVE") 16 else 32

        for (i in 0 until markers) {
            val a = i * (2f * Math.PI.toFloat() / markers)
            drawCube(
                cos(a) * zoneRadius, -0.34f, sin(a) * zoneRadius,
                0.30f, 0.12f, 0.30f,
                0.10f, 0.70f, 0.95f
            )
        }
    }

    private fun drawPlayer() {
        val colors = when (selectedCharacter) {
            "VOLT" -> floatArrayOf(0.72f, 0.30f, 0.92f)
            "EMBER" -> floatArrayOf(0.95f, 0.34f, 0.12f)
            else -> floatArrayOf(0.12f, 0.62f, 0.86f)
        }

        drawCube(
            playerX, playerY + 0.98f, playerZ,
            0.58f, 0.76f, 0.40f,
            colors[0], colors[1], colors[2]
        )

        drawCube(
            playerX, playerY + 1.62f, playerZ,
            0.43f, 0.43f, 0.43f,
            0.82f, 0.68f, 0.52f
        )

        drawCube(
            playerX, playerY + 1.86f, playerZ,
            0.48f, 0.16f, 0.46f,
            0.16f, 0.20f, 0.24f
        )

        drawCube(
            playerX, playerY + 1.02f, playerZ + 0.27f,
            0.38f, 0.52f, 0.20f,
            0.16f, 0.20f, 0.28f
        )

        drawCube(
            playerX - 0.22f, playerY + 0.36f, playerZ,
            0.20f, 0.65f, 0.22f,
            0.10f, 0.16f, 0.28f
        )

        drawCube(
            playerX + 0.22f, playerY + 0.36f, playerZ,
            0.20f, 0.65f, 0.22f,
            0.10f, 0.16f, 0.28f
        )
    }

    private fun drawBots() {
        bots.filter { it.active }.forEach { bot ->
            drawCube(bot.x, 0.72f, bot.z, 0.72f, 1.42f, 0.72f, 0.88f, 0.36f, 0.20f)
            drawCube(bot.x, 1.52f, bot.z, 0.40f, 0.40f, 0.40f, 0.70f, 0.56f, 0.42f)
        }
    }

    private fun drawPickups() {
        pickups.filter { it.active }.forEach { item ->
            val color = when (item.type) {
                0 -> floatArrayOf(0.95f, 0.80f, 0.16f)
                1 -> floatArrayOf(0.15f, 0.85f, 0.48f)
                2 -> floatArrayOf(0.18f, 0.68f, 0.95f)
                else -> floatArrayOf(0.72f, 0.76f, 0.82f)
            }

            drawCube(
                item.x, 0.22f, item.z,
                0.48f, 0.42f, 0.48f,
                color[0], color[1], color[2]
            )
        }
    }

    private fun drawShots() {
        shots.forEach { shot ->
            drawCube(
                shot.x, 1f, shot.z,
                0.14f, 0.14f, 0.32f,
                1f, 0.88f, 0.20f
            )
        }
    }

    private fun updateShots() {
        val iterator = shots.iterator()

        while (iterator.hasNext()) {
            val shot = iterator.next()
            shot.x += shot.vx
            shot.z += shot.vz
            shot.life--

            var hit = false

            bots.filter { it.active }.forEach { bot ->
                val dx = bot.x - shot.x
                val dz = bot.z - shot.z

                if (sqrt(dx * dx + dz * dz) < 0.9f) {
                    bot.hp--

                    if (bot.hp <= 0 && bot.active) {
                        bot.active = false
                        totalKills++
                        matchKills++
                    }

                    hit = true
                }
            }

            if (hit || shot.life <= 0) iterator.remove()
        }

        targetsRemaining = bots.count { it.active }
    }

    private fun updateBots() {
        bots.filter { it.active }.forEach { bot ->
            val dx = playerX - bot.x
            val dz = playerZ - bot.z
            val distance = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)

            if (distance < 17f && distance > 1.5f) {
                bot.x += dx / distance * 0.018f
                bot.z += dz / distance * 0.018f
            } else if (distance <= 1.5f && ticks % 55 == 0) {
                health = (health - if (armor > 0) 1 else 3).coerceAtLeast(0)
                if (armor > 0) armor--
            }
        }
    }

    private fun collectPickups() {
        pickups.filter { it.active }.forEach { item ->
            val dx = playerX - item.x
            val dz = playerZ - item.z

            if (sqrt(dx * dx + dz * dz) < 1.25f) {
                item.active = false

                when (item.type) {
                    0 -> ammoPacks++
                    1 -> medkits++
                    2 -> health = (health + 20).coerceAtMost(100)
                    else -> armor = (armor + 25).coerceAtMost(100)
                }
            }
        }
    }

    private fun countResult(won: Boolean) {
        if (resultCounted) return
        resultCounted = true
        totalMatches++

        if (won) totalWins++ else totalLosses++
    }

    fun loadProfile(
        kills: Int,
        wins: Int,
        matches: Int,
        losses: Int,
        quality: String,
        character: String
    ) {
        totalKills = kills.coerceAtLeast(0)
        totalWins = wins.coerceAtLeast(0)
        totalMatches = matches.coerceAtLeast(0)
        totalLosses = losses.coerceAtLeast(0)

        graphicsQuality = quality
            .takeIf { it in listOf("LEVE", "MEDIA", "ALTA") } ?: "LEVE"

        selectedCharacter = character
            .takeIf { it in listOf("NOVA", "VOLT", "EMBER") } ?: "NOVA"
    }

    fun startMatch(mode: String = "SOLO") {
        resetMatch()
        matchKills = 0
        resultCounted = false
        selectedMode = mode
        matchStarted = true
        matchFinished = false
        dropPhase = "AVIÃO"
        ticks = 0
    }

    fun cycleCharacter() {
        selectedCharacter = when (selectedCharacter) {
            "NOVA" -> "VOLT"
            "VOLT" -> "EMBER"
            else -> "NOVA"
        }
    }

    fun cycleWeapon() {
        weaponIndex = (weaponIndex + 1) % weaponNames.size
        selectedWeapon = weaponNames[weaponIndex]
        ammo = magazines[weaponIndex]
        reloadTicks = 0
    }

    fun toggleInventory() {
        inventoryOpen = !inventoryOpen
    }

    fun toggleDoor() {
        if (nearDoor) doorOpen = !doorOpen
    }

    fun cycleGraphicsQuality() {
        graphicsQuality = when (graphicsQuality) {
            "LEVE" -> "MEDIA"
            "MEDIA" -> "ALTA"
            else -> "LEVE"
        }
    }

    fun useMedkit() {
        if (medkits > 0 && health in 1..79) {
            medkits--
            health = (health + 35).coerceAtMost(100)
        }
    }

    fun resetMatch() {
        health = 100
        armor = 0
        weaponIndex = 1
        selectedWeapon = weaponNames[weaponIndex]
        ammo = magazines[weaponIndex]

        ammoPacks = 1
        medkits = 1

        playerX = 0f
        playerZ = 0f
        playerY = 0f
        yaw = 0f

        jumpVelocity = 0f
        grounded = true

        zoneSeconds = 180
        zoneRadius = 24f
        zoneDamageTicks = 0

        ticks = 0
        reloadTicks = 0
        fireCooldown = 0

        bots.clear()
        bots.addAll(
            listOf(
                Bot(-8f, -8f),
                Bot(12f, -9f),
                Bot(-13f, 8f),
                Bot(15f, 14f)
            )
        )

        targetsRemaining = bots.size

        pickups.clear()
        pickups.addAll(
            listOf(
                Pickup(4f, 5f, 0),
                Pickup(-22f, 4f, 1),
                Pickup(24f, -2f, 2),
                Pickup(-25f, -22f, 0),
                Pickup(22f, 24f, 1),
                Pickup(2f, -30f, 0),
                Pickup(27f, -24f, 3),
                Pickup(-29f, 18f, 3)
            )
        )

        shots.clear()

        matchFinished = false
        matchStarted = false
        inventoryOpen = false
        doorOpen = false
        nearDoor = false

        dropPhase = "AVIÃO"
        dropSeconds = 5
        mapArea = "VALE CENTRAL"
        matchMessage = "ESCOLHA UM MODO"
    }

    fun setMovement(x: Float, y: Float) {
        moveX = x
        moveY = y
    }

    fun addLookDelta(delta: Float) {
        look += delta
    }

    fun requestJump() {
        jumpRequested = true
    }

    fun requestFire() {
        fireRequested = true
    }

    fun requestReload() {
        reloadRequested = true
    }

    private fun drawCube(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)

        GLES2
