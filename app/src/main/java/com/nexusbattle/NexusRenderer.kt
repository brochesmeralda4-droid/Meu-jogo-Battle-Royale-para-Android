package com.nexusbattle

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class NexusRenderer : GLSurfaceView.Renderer {

    var health = 100
        private set
    var armor = 0
        private set
    var ammo = 30
        private set
    var ammoPacks = 2
        private set
    var medkits = 2
        private set
    var targetsRemaining = 4
        private set

    var selectedWeapon = "RIFLE"
        private set
    var selectedMode = "SOLO"
        private set
    var selectedCharacter = "NOVA"
        private set
    var graphicsQuality = "LEVE"
        private set

    var matchStarted = false
        private set
    var matchFinished = false
        private set
    var matchMessage = "ESCOLHA UM MODO"
        private set
    var inventoryOpen = false
        private set

    var mapArea = "VALE CENTRAL"
        private set
    var zoneSeconds = 180
        private set
    var zoneRadius = 25f
        private set
    var dropPhase = "AVIÃO"
        private set
    var playerMapX = 0f
        private set
    var playerMapZ = 0f
        private set
    var nearDoor = false
        private set
    var doorOpen = false
        private set

    var totalKills = 0
        private set
    var totalWins = 0
        private set
    var totalMatches = 0
        private set
    var totalLosses = 0
        private set

    private var playerX = 0f
    private var playerZ = 0f
    private var playerY = 0f
    private var yaw = 0f
    private var moveX = 0f
    private var moveY = 0f
    private var lookDelta = 0f

    private var ticks = 0
    private var fireCooldown = 0
    private var reloadTicks = 0
    private var zoneDamageTicks = 0
    private var jumpVelocity = 0f
    private var grounded = true
    private var jumpRequested = false
    private var fireRequested = false
    private var reloadRequested = false
    private var resultCounted = false
    private var weaponIndex = 1

    private val weapons = listOf(
        "PISTOLA", "RIFLE", "PRECISAO", "SMG", "ESCOPETA"
    )

    private val magazines = listOf(12, 30, 5, 40, 8)

    private data class Bot(
        var x: Float,
        var z: Float,
        var hp: Int = 4,
        var active: Boolean = true
    )

    private data class Pickup(
        val x: Float,
        val z: Float,
        val type: Int,
        var active: Boolean = true
    )

    private data class Projectile(
        var x: Float,
        var z: Float,
        val vx: Float,
        val vz: Float,
        var life: Int = 80
    )

    private val bots = mutableListOf<Bot>()
    private val pickups = mutableListOf<Pickup>()
    private val projectiles = mutableListOf<Projectile>()

    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val vp = FloatArray(16)
    private val mvp = FloatArray(16)

    private var program = 0
    private var positionHandle = 0
    private var matrixHandle = 0
    private var colorHandle = 0

    private val cube: FloatBuffer = makeBuffer(
        floatArrayOf(
            -0.5f,-0.5f, 0.5f,  0.5f,-0.5f, 0.5f,  0.5f, 0.5f, 0.5f,
            -0.5f,-0.5f, 0.5f,  0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
             0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f, 0.5f,-0.5f,
             0.5f,-0.5f,-0.5f, -0.5f, 0.5f,-0.5f,  0.5f, 0.5f,-0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f,-0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
            -0.5f,-0.5f,-0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f,-0.5f,
             0.5f,-0.5f, 0.5f,  0.5f,-0.5f,-0.5f,  0.5f, 0.5f,-0.5f,
             0.5f,-0.5f, 0.5f,  0.5f, 0.5f,-0.5f,  0.5f, 0.5f, 0.5f,
            -0.5f, 0.5f, 0.5f,  0.5f, 0.5f, 0.5f,  0.5f, 0.5f,-0.5f,
            -0.5f, 0.5f, 0.5f,  0.5f, 0.5f,-0.5f, -0.5f, 0.5f,-0.5f,
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f, 0.5f,-0.5f, 0.5f,
            -0.5f,-0.5f,-0.5f, 0.5f,-0.5f, 0.5f, -0.5f,-0.5f, 0.5f
        )
    )

    init {
        resetMatch()
    }

    override fun onSurfaceCreated(
        gl: GL10?,
        config: EGLConfig?
    ) {
        GLES20.glClearColor(0.48f, 0.70f, 0.82f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        val vertexShader = """
            uniform mat4 uMvp;
            attribute vec4 aPosition;
            void main() {
                gl_Position = uMvp * aPosition;
            }
        """.trimIndent()

        val fragmentShader = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """.trimIndent()

        program = createProgram(vertexShader, fragmentShader)
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        matrixHandle = GLES20.glGetUniformLocation(program, "uMvp")
        colorHandle = GLES20.glGetUniformLocation(program, "uColor")
    }

    override fun onSurfaceChanged(
        gl: GL10?,
        width: Int,
        height: Int
    ) {
        GLES20.glViewport(0, 0, width, height)

        Matrix.perspectiveM(
            projection,
            0,
            62f,
            width.toFloat() / height.coerceAtLeast(1),
            0.1f,
            120f
        )
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(
            GLES20.GL_COLOR_BUFFER_BIT or
                GLES20.GL_DEPTH_BUFFER_BIT
        )

        yaw += lookDelta
        lookDelta = 0f

        if (matchStarted && !matchFinished) {
            updateGame()
        }

        val cameraX = playerX - sin(yaw) * 6f
        val cameraZ = playerZ + cos(yaw) * 6f

        Matrix.setLookAtM(
            view, 0,
            cameraX, 4f + playerY, cameraZ,
            playerX, 1f + playerY, playerZ,
            0f, 1f, 0f
        )

        Matrix.multiplyMM(
            vp, 0,
            projection, 0,
            view, 0
        )

        drawCube(
            0f, -0.5f, 0f,
            80f, 0.2f, 80f,
            0.25f, 0.45f, 0.28f
        )

        drawMap()
        drawPlayer()
        drawBots()
        drawPickups()
        drawProjectiles()
    }

    private fun updateGame() {
        ticks++

        if (dropPhase != "NO CHÃO") {
            dropPhase = when {
                ticks < 120 -> "AVIÃO"
                ticks < 300 -> "PARAQUEDAS"
                else -> "NO CHÃO"
            }

            if (dropPhase == "NO CHÃO") {
                playerY = 0f
                grounded = true
            } else {
                playerY = (12f - ticks / 25f).coerceAtLeast(0.8f)
            }
        }

        if (jumpRequested && grounded) {
            jumpVelocity = 4.5f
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
                ammoPacks--
                reloadTicks = 50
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

        playerX = (
            playerX + (rightX * moveX - forwardX * moveY) * 0.085f
        ).coerceIn(-34f, 34f)

        playerZ = (
            playerZ + (rightZ * moveX - forwardZ * moveY) * 0.085f
        ).coerceIn(-34f, 34f)

        playerMapX = playerX
        playerMapZ = playerZ

        nearDoor = distance(
            playerX, playerZ, -17f, -13f
        ) < 3f

        mapArea = when {
            playerZ < -10f && playerX < 0f -> "VILA ABANDONADA"
            playerZ < -10f -> "DISTRITO INDUSTRIAL"
            playerZ > 10f && playerX < 0f -> "BASE FLORESTAL"
            playerZ > 10f -> "COLINAS DO LESTE"
            else -> "VALE CENTRAL"
        }

        if (
            fireRequested &&
            ammo > 0 &&
            fireCooldown == 0 &&
            reloadTicks == 0
        ) {
            projectiles.add(
                Projectile(
                    playerX,
                    playerZ,
                    sin(yaw) * 0.35f,
                    -cos(yaw) * 0.35f
                )
            )

            ammo--
            fireCooldown = 10
        }

        fireRequested = false

        if (ticks % 60 == 0 && zoneSeconds > 0) {
            zoneSeconds--
        }

        if (ticks % 600 == 0 && zoneRadius > 6f) {
            zoneRadius -= 1.5f
        }

        if (distance(playerX, playerZ, 0f, 0f) > zoneRadius) {
            zoneDamageTicks++

            if (zoneDamageTicks >= 60) {
                health = (health - 3).coerceAtLeast(0)
                zoneDamageTicks = 0
            }
        } else {
            zoneDamageTicks = 0
        }

        updateProjectiles()
        updateBots()
        collectPickups()

        targetsRemaining = bots.count { it.active }

        if (health <= 0) {
            matchFinished = true
            matchMessage = "VOCE FOI ELIMINADO"
            countResult(false)
        } else if (targetsRemaining == 0) {
            matchFinished = true
            matchMessage = "VITORIA!"
            countResult(true)
        }
    }

    private fun drawMap() {
        drawCube(
            -16f, 0.3f, -15f,
            9f, 1f, 7f,
            0.42f, 0.44f, 0.48f
        )

        drawCube(
            17f, 0.3f, -16f,
            10f, 1f, 8f,
            0.48f, 0.40f, 0.28f
        )

        drawCube(
            -17f, 0.3f, 16f,
            8f, 1f, 7f,
            0.36f, 0.40f, 0.45f
        )

        drawCube(
            17f, 0.3f, 16f,
            8f, 1f, 7f,
            0.48f, 0.48f, 0.40f
        )

        drawCube(
            0f, -0.35f, 0f,
            3f, 0.1f, 75f,
            0.20f, 0.22f, 0.24f
        )

        if (!doorOpen) {
            drawCube(
                -17f, 1f, -13f,
                1.2f, 2f, 0.15f,
                0.35f, 0.20f, 0.12f
            )
        }

        val treeCount = when (graphicsQuality) {
            "LEVE" -> 6
            "MEDIA" -> 9
            else -> 12
        }

        for (i in 0 until treeCount) {
            val x = (i % 4) * 14f - 21f
            val z = (i / 4) * 20f - 10f

            drawCube(
                x, 0.5f, z,
                0.3f, 1f, 0.3f,
                0.35f, 0.22f, 0.12f
            )

            drawCube(
                x, 1.3f, z,
                1.3f, 1.4f, 1.3f,
                0.12f, 0.40f, 0.18f
            )
        }

        val count = if (graphicsQuality == "LEVE") 16 else 32

        for (i in 0 until count) {
            val angle = i * (2f * Math.PI.toFloat() / count)

            drawCube(
                cos(angle) * zoneRadius,
                -0.34f,
                sin(angle) * zoneRadius,
                0.3f, 0.12f, 0.3f,
                0.1f, 0.7f, 0.95f
            )
        }
    }

    private fun drawPlayer() {
        val color = when (selectedCharacter) {
            "VOLT" -> floatArrayOf(0.72f, 0.30f, 0.92f)
            "EMBER" -> floatArrayOf(0.95f, 0.34f, 0.12f)
            else -> floatArrayOf(0.12f, 0.62f, 0.86f)
        }

        drawCube(
            playerX, playerY + 0.95f, playerZ,
            0.58f, 0.8f, 0.4f,
            color[0], color[1], color[2]
        )

        drawCube(
            playerX, playerY + 1.6f, playerZ,
            0.42f, 0.42f, 0.42f,
            0.82f, 0.68f, 0.52f
        )

        drawCube(
            playerX - 0.2f, playerY + 0.3f, playerZ,
            0.2f, 0.6f, 0.2f,
            0.1f, 0.16f, 0.28f
        )

        drawCube(
            playerX + 0.2f, playerY + 0.3f, playerZ,
            0.2f, 0.6f, 0.2f,
            0.1f, 0.16f, 0.28f
        )
    }

    private fun drawBots() {
        bots.filter { it.active }.forEach { bot ->
            drawCube(
                bot.x, 0.75f, bot.z,
                0.7f, 1.4f, 0.7f,
                0.88f, 0.36f, 0.2f
            )
        }
    }

    private fun drawPickups() {
        pickups.filter { it.active }.forEach { item ->
            val color = when (item.type) {
                0 -> floatArrayOf(0.95f, 0.8f, 0.16f)
                1 -> floatArrayOf(0.15f, 0.85f, 0.48f)
                2 -> floatArrayOf(0.18f, 0.68f, 0.95f)
                else -> floatArrayOf(0.72f, 0.76f, 0.82f)
            }

            drawCube(
                item.x, 0.25f, item.z,
                0.45f, 0.4f, 0.45f,
                color[0], color[1], color[2]
            )
        }
    }

    private fun drawProjectiles() {
        projectiles.forEach { shot ->
            drawCube(
                shot.x, 1f, shot.z,
                0.12f, 0.12f, 0.3f,
                1f, 0.88f, 0.2f
            )
        }
    }

    private fun updateProjectiles() {
        val iterator = projectiles.iterator()

        while (iterator.hasNext()) {
            val shot = iterator.next()

            shot.x += shot.vx
            shot.z += shot.vz
            shot.life--

            var hit = false

            bots.filter { it.active }.forEach { bot ->
                if (distance(shot.x, shot.z, bot.x, bot.z) < 0.9f) {
                    bot.hp--
                    hit = true

                    if (bot.hp <= 0) {
                        bot.active = false
                        totalKills++
                    }
                }
            }

            if (hit || shot.life <= 0) {
                iterator.remove()
            }
        }
    }

    private fun updateBots() {
        bots.filter { it.active }.forEach { bot ->
            val dx = playerX - bot.x
            val dz = playerZ - bot.z
            val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)

            if (d < 17f && d > 1.5f) {
                bot.x += dx / d * 0.018f
                bot.z += dz / d * 0.018f
            } else if (d <= 1.5f && ticks % 55 == 0) {
                health = (health - 3).coerceAtLeast(0)
            }
        }
    }

    private fun collectPickups() {
        pickups.filter { it.active }.forEach { item ->
            if (distance(playerX, playerZ, item.x, item.z) < 1.2f) {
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

    private fun distance(
        x1: Float,
        z1: Float,
        x2: Float,
        z2: Float
    ): Float {
        val dx = x1 - x2
        val dz = z1 - z2
        return sqrt(dx * dx + dz * dz)
    }

    private fun countResult(won: Boolean) {
        if (resultCounted) return

        resultCounted = true
        totalMatches++

        if (won) {
            totalWins++
        } else {
            totalLosses++
        }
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

        graphicsQuality = quality.takeIf {
            it in listOf("LEVE", "MEDIA", "ALTA")
        } ?: "LEVE"

        selectedCharacter = character.takeIf {
            it in listOf("NOVA", "VOLT", "EMBER")
        } ?: "NOVA"
    }

    fun startMatch(mode: String = "SOLO") {
        resetMatch()
        selectedMode = mode
        matchStarted = true
        matchFinished = false
        resultCounted = false
    }

    fun cycleCharacter() {
        selectedCharacter = when (selectedCharacter) {
            "NOVA" -> "VOLT"
            "VOLT" -> "EMBER"
            else -> "NOVA"
        }
    }

    fun cycleWeapon() {
        weaponIndex = (weaponIndex + 1) % weapons.size
        selectedWeapon = weapons[weaponIndex]
        ammo = magazines[weaponIndex]
        reloadTicks = 0
    }

    fun toggleInventory() {
        inventoryOpen = !inventoryOpen
    }

    fun toggleDoor() {
        if (nearDoor) {
            doorOpen = !doorOpen
        }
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
        ammo = 30
        ammoPacks = 2
        medkits = 2

        weaponIndex = 1
        selectedWeapon = weapons[weaponIndex]

        playerX = 0f
        playerZ = 0f
        playerY = 0f
        yaw = 0f

        moveX = 0f
        moveY = 0f

        jumpVelocity = 0f
        grounded = true

        zoneSeconds = 180
        zoneRadius = 25f
        zoneDamageTicks = 0

        ticks = 0
        fireCooldown = 0
        reloadTicks = 0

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

        projectiles.clear()

        matchStarted = false
        matchFinished = false
        matchMessage = "ESCOLHA UM MODO"
        inventoryOpen = false
        doorOpen = false
        nearDoor = false

        dropPhase = "AVIÃO"
        mapArea = "VALE CENTRAL"
        playerMapX = 0f
        playerMapZ = 0f
    }

    fun setMovement(x: Float, y: Float) {
        moveX = x.coerceIn(-1f, 1f)
        moveY = y.coerceIn(-1f, 1f)
    }

    fun addLookDelta(delta: Float) {
        lookDelta += delta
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
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)

        GLES20.glUseProgram(program)

        cube.position(0)
        GLES20.glEnableVertexAttribArray(positionHandle)

        GLES20.glVertexAttribPointer(
            positionHandle,
            3,
            GLES20.GL_FLOAT,
            false,
            0,
            cube
        )

        GLES20.glUniformMatrix4fv(
            matrixHandle,
            1,
            false,
            mvp,
            0
        )

        GLES20.glUniform4f(
            colorHandle,
            r,
            g,
            b,
            1f
        )

        GLES20.glDrawArrays(
 
