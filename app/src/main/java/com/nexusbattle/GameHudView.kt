package com.nexusbattle

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.sqrt

class GameHudView(context: Context, private val game: NexusGameView) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var joyPointer = -1
    private var lookPointer = -1
    private var firePointer = -1
    private var joyX = 0f
    private var joyY = 0f
    private var joyCenterX = 0f
    private var joyCenterY = 0f
    private var jumpPressed = false
    private var firePressed = false
    private var settingsOpen = false
    private var characterOpen = false
    private var lastLookX = 0f

    private val jumpRect = RectF()
    private val fireRect = RectF()
    private val reloadRect = RectF()
    private val menuSolo = RectF()
    private val menuDuo = RectF()
    private val menuSquad = RectF()
    private val menuCharacter = RectF()
    private val inventoryRect = RectF()
    private val medkitRect = RectF()
    private val closeInventoryRect = RectF()
    private val restartRect = RectF()
    private val weaponRect = RectF()
    private val settingsRect = RectF()
    private val qualityRect = RectF()
    private val closeSettingsRect = RectF()
    private val doorRect = RectF()
    private val characterCycleRect = RectF()
    private val characterCloseRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val r = game.gameRenderer

        if (!r.matchStarted && !r.matchFinished) {
            drawDim(canvas, w, h)
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = h * 0.085f
            canvas.drawText("NEXUS BATTLE", w / 2f, h * 0.27f, paint)

            paint.textSize = h * 0.028f
            paint.color = 0xFFB9C7D8.toInt()
            canvas.drawText("BATTLE ROYALE - BUILD 1.1.1", w / 2f, h * 0.34f, paint)

            menuSolo.set(w * 0.20f, h * 0.43f, w * 0.39f, h * 0.55f)
            menuDuo.set(w * 0.405f, h * 0.43f, w * 0.595f, h * 0.55f)
            menuSquad.set(w * 0.61f, h * 0.43f, w * 0.80f, h * 0.55f)

            drawButton(canvas, menuSolo, "SOLO", 0xFF238A63.toInt(), h)
            drawButton(canvas, menuDuo, "DUO BOT", 0xFF315B83.toInt(), h)
            drawButton(canvas, menuSquad, "SQUAD BOT", 0xFF315B83.toInt(), h)

            menuCharacter.set(w * 0.34f, h * 0.61f, w * 0.66f, h * 0.70f)
            drawButton(canvas, menuCharacter, "PERSONAGEM: ${r.selectedCharacter}", 0xFF7550A8.toInt(), h)

            settingsRect.set(w * 0.40f, h * 0.74f, w * 0.60f, h * 0.82f)
            drawButton(canvas, settingsRect, "CONFIGURACOES", 0xFF42536A.toInt(), h)

            paint.textSize = h * 0.021f
            paint.color = 0xFFCBD5E1.toInt()
            canvas.drawText("PARTIDAS OFFLINE COM BOTS", w / 2f, h * 0.87f, paint)
            canvas.drawText(
                "ELIMINACOES ${r.totalKills} - VITORIAS ${r.totalWins} - PARTIDAS ${r.totalMatches}",
                w / 2f, h * 0.91f, paint
            )

            paint.textAlign = Paint.Align.LEFT

            if (settingsOpen) drawSettings(canvas, w, h, r)
            if (characterOpen) drawCharacterPanel(canvas, w, h, r)

            postInvalidateDelayed(150)
            return
        }

        drawGameHud(canvas, w, h, r)

        if (r.inventoryOpen) drawInventory(canvas, w, h, r)
        if (settingsOpen) drawSettings(canvas, w, h, r)
        if (characterOpen) drawCharacterPanel(canvas, w, h, r)

        if (r.matchFinished) {
            drawDim(canvas, w, h)
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = h * 0.075f
            canvas.drawText(r.matchMessage, w / 2f, h * 0.39f, paint)

            restartRect.set(w * 0.35f, h * 0.50f, w * 0.65f, h * 0.63f)
            drawButton(canvas, restartRect, "JOGAR NOVAMENTE", 0xFF238A63.toInt(), h)
            paint.textAlign = Paint.Align.LEFT
        }

        postInvalidateDelayed(100)
    }

    private fun drawGameHud(canvas: Canvas, w: Float, h: Float, r: NexusRenderer) {
        joyCenterX = w * 0.14f
        joyCenterY = h * 0.78f
        val radius = h * 0.105f

        paint.color = 0x55333333
        canvas.drawCircle(joyCenterX, joyCenterY, radius, paint)

        paint.color = 0x88FFFFFF.toInt()
        canvas.drawCircle(joyCenterX, joyCenterY, radius * 0.72f, paint)

        paint.color = 0xCC253B55.toInt()
        canvas.drawCircle(
            joyCenterX + joyX * radius * 0.65f,
            joyCenterY + joyY * radius * 0.65f,
            radius * 0.34f,
            paint
        )

        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = h * 0.032f
        canvas.drawText("NEXUS BATTLE", w * 0.035f, h * 0.065f, paint)

        val bar = RectF(w * 0.035f, h * 0.09f, w * 0.23f, h * 0.115f)
        paint.color = 0xAA111827.toInt()
        canvas.drawRoundRect(bar, 9f, 9f, paint)

        paint.color = 0xFF42D392.toInt()
        canvas.drawRoundRect(
            RectF(bar.left, bar.top, bar.left + bar.width() * r.health / 100f, bar.bottom),
            9f, 9f, paint
        )

        paint.color = Color.WHITE
        paint.textSize = h * 0.022f

        canvas.drawText(
            "VIDA ${r.health} COLETE ${r.armor} BOTS ${r.targetsRemaining}",
            w * 0.035f, h * 0.15f, paint
        )

        canvas.drawText(
            "${r.selectedWeapon} ${r.ammo} - ${r.selectedMode}",
            w * 0.035f, h * 0.185f, paint
        )

        canvas.drawText(
            "${r.mapArea} - ZONA ${r.zoneSeconds}s - ${r.dropPhase}",
            w * 0.035f, h * 0.22f, paint
        )

        val br = h * 0.072f
        jumpRect.set(w - br * 3.1f, h - br * 2.5f, w - br * 1.1f, h - br * 0.5f)

        paint.color = if (jumpPressed) 0xDD42D392.toInt() else 0xAA253B55.toInt()
        canvas.drawCircle(jumpRect.centerX(), jumpRect.centerY(), br, paint)

        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = h * 0.025f
        canvas.drawText("PULAR", jumpRect.centerX(), jumpRect.centerY() + h * 0.009f, paint)

        val fr = h * 0.067f
        fireRect.set(w - fr * 2.9f, h * 0.46f, w - fr * 0.9f, h * 0.46f + fr * 2f)

        paint.color = if (firePressed) 0xFF42D392.toInt() else 0xCC9B3D36.toInt()
        canvas.drawCircle(fireRect.centerX(), fireRect.centerY(), fr, paint)

        paint.color = Color.WHITE
        paint.textSize = h * 0.024f
        canvas.drawText("ATIRAR", fireRect.centerX(), fireRect.centerY() + h * 0.008f, paint)

        reloadRect.set(w - h * 0.20f, h * 0.16f, w - h * 0.035f, h * 0.25f)
        drawButton(canvas, reloadRect, "RECARREGAR", 0xAA253B55.toInt(), h)

        if (r.nearDoor) {
            doorRect.set(w * 0.43f, h * 0.77f, w * 0.62f, h * 0.86f)
            drawButton(
                canvas, doorRect,
                if (r.doorOpen) "FECHAR PORTA" else "ABRIR PORTA",
                0xFF8A5A32.toInt(), h
            )
        } else {
            doorRect.setEmpty()
        }

        inventoryRect.set(w * 0.36f, h * 0.035f, w * 0.49f, h * 0.105f)
        drawButton(canvas, inventoryRect, "MOCHILA", 0xAA253B55.toInt(), h)

        weaponRect.set(w * 0.51f, h * 0.035f, w * 0.64f, h * 0.105f)
        drawButton(canvas, weaponRect, "TROCAR ARMA", 0xAA253B55.toInt(), h)

        settingsRect.set(w * 0.66f, h * 0.035f, w * 0.79f, h * 0.105f)
        drawButton(canvas, settingsRect, "OPCOES", 0xAA253B55.toInt(), h)

        val mapSize = h * 0.22f
        val mapLeft = w - mapSize - h * 0.035f
        val mapTop = h * 0.29f

        paint.color = 0xCC101C2B.toInt()
        canvas.drawRoundRect(
            RectF(mapLeft, mapTop, mapLeft + mapSize, mapTop + mapSize),
            12f, 12f, paint
        )

        paint.color = 0xFF718A79.toInt()
        canvas.drawRect(
            mapLeft + 5f, mapTop + 5f,
            mapLeft + mapSize - 5f, mapTop + mapSize - 5f, paint
        )

        paint.color = 0xFF47BCEB.toInt()
        canvas.drawCircle(
            mapLeft + mapSize / 2f,
            mapTop + mapSize / 2f,
            mapSize * (r.zoneRadius / 80f).coerceIn(0.08f, 0.45f),
            paint
        )

        paint.color = 0xFF718A79.toInt()
        canvas.drawCircle(
            mapLeft + mapSize / 2f,
            mapTop + mapSize / 2f,
            mapSize * 0.40f,
            paint
        )

        val px = mapLeft + mapSize * (0.5f + r.playerMapX / 80f).coerceIn(0.04f, 0.96f)
        val py = mapTop + mapSize * (0.5f + r.playerMapZ / 80f).coerceIn(0.04f, 0.96f)

        paint.color = Color.WHITE
        canvas.drawCircle(px, py, 5f, paint)

        paint.textAlign = Paint.Align.LEFT
        paint.textSize = h * 0.018f
        canvas.drawText("MAPA", mapLeft + 4f, mapTop - 6f, paint)
    }

    private fun drawInventory(canvas: Canvas, w: Float, h: Float, r: NexusRenderer) {
        drawDim(canvas, w, h)

        val panel = RectF(w * 0.29f, h * 0.16f, w * 0.71f, h * 0.84f)
        paint.color = 0xF0192638.toInt()
        canvas.drawRoundRect(panel, 22f, 22f, paint)

        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = h * 0.05f
        canvas.drawText("MOCHILA", w / 2f, h * 0.27f, paint)

        paint.textSize = h * 0.029f
        canvas.drawText("Pacotes de municao: ${r.ammoPacks}", w / 2f, h * 0.39f, paint)
        canvas.drawText("Kits medicos: ${r.medkits}", w / 2f, h * 0.45f, paint)
        canvas.drawText("Municao: ${r.ammo}", w / 2f, h * 0.51f, paint)
        canvas.drawText("Colete: ${r.armor}%", w / 2f, h * 0.57f, paint)

        medkitRect.set(w * 0.36f, h * 0.64f, w * 0.64f, h * 0.72f)
        drawButton(canvas, medkitRect, "USAR KIT MEDICO", 0xFF238A63.toInt(), h)

        closeInventoryRect.set(w * 0.36f, h * 0.75f, w * 0.64f, h * 0.82f)
        drawButton(canvas, closeInventoryRect, "FECHAR", 0xFF42536A.toInt(), h)

        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawSettings(canvas: Canvas, w: Float, h: Float, r: NexusRenderer) {
        drawDim(canvas, w, h)

        val panel = RectF(w * 0.31f, h * 0.20f, w * 0.69f, h * 0.80f)
        paint.color = 0xF0192638.toInt()
        canvas.drawRoundRect(panel, 22f, 22f, paint)

        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = h * 0.05f
        canvas.drawText("CONFIGURACOES", w / 2f, h * 0.31f, paint)

        paint.textSize = h * 0.029f
        canvas.drawText("Qualidade grafica: ${r.graphicsQuality}", w / 2f, h * 0.43f, paint)

        qualityRect.set(w * 0.37f, h * 0.49f, w * 0.63f, h * 0.59f)
        drawButton(canvas, qualityRect, "ALTERAR QUALIDADE", 0xFF315B83.toInt(), h)

        closeSettingsRect.set(w * 0.39f, h * 0.66f, w * 0.61f, h * 0.75f)
        drawButton(canvas, closeSettingsRect, "FECHAR", 0xFF42536A.toInt(), h)

        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawCharacterPanel(canvas: Canvas, w: Float, h: Float, r: NexusRenderer) {
        drawDim(canvas, w, h)

        val panel = RectF(w * 0.29f, h * 0.20f, w * 0.71f, h * 0.80f)
        paint.color = 0xF0192638.toInt()
        canvas.drawRoundRect(panel, 22f, 22f, paint)

        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = h * 0.05f
        canvas.drawText("SELECAO DE PERSONAGEM", w / 2f, h * 0.32f, paint)

        paint.textSize = h * 0.04f
        canvas.drawText(r.selectedCharacter, w / 2f, h * 0.46f, paint)

        paint.textSize = h * 0.024f
        val desc = when (r.selectedCharacter) {
            "VOLT" -> "Especialista em tecnologia"
            "EMBER" -> "Explorador resistente"
            else -> "Operadora versatil"
        }
        canvas.drawText(desc, w / 2f, h * 0.52f, paint)

        characterCycleRect.set(w * 0.35f, h * 0.59f, w * 0.65f, h * 0.68f)
        drawButton(canvas, characterCycleRect, "PROXIMO PERSONAGEM", 0xFF7550A8.toInt(), h)

        characterCloseRect.set(w * 0.39f, h * 0.70f, w * 0.61f, h * 0.77f)
        drawButton(canvas, characterCloseRect, "VOLTAR", 0xFF42536A.toInt(), h)

        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawDim(canvas: Canvas, w: Float, h: Float) {
        paint.color = 0xBB07111F.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawButton(
        canvas: Canvas,
        rect: RectF,
        label: String,
        color: Int,
        h: Float
    ) {
        paint.color = color
        canvas.drawRoundRect(rect, 16f, 16f, paint)

        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = h * 0.025f
        canvas.drawText(label, rect.centerX(), rect.centerY() + h * 0.009f, paint)

        paint.textAlign = Paint.Align.LEFT
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val h = height.toFloat().coerceAtLeast(1f)
        val radius = h * 0.105f
        val r = game.gameRenderer

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = event.actionIndex
                val x = event.getX(i)
                val y = event.getY(i)
                val id = event.getPointerId(i)

                if (characterOpen) {
                    if (characterCycleRect.contains(x, y)) r.cycleCharacter()
                    else if (characterCloseRect.contains(x, y)) characterOpen = false
                    invalidate()
                    return true
                }

                if (settingsOpen) {
                    if (qualityRect.contains(x, y)) r.cycleGraphicsQuality()
                    else if (closeSettingsRect.contains(x, y)) settingsOpen = false
                    invalidate()
                    return true
                }

                if (!r.matchStarted && !r.matchFinished) {
                    when {
                        menuSolo.contains(x, y) -> r.startMatch("SOLO")
                        menuDuo.contains(x, y) -> r.startMatch("DUO")
                        menuSquad.contains(x, y) -> r.startMatch("SQUAD")
                        menuCharacter.contains(x, y) -> characterOpen = true
                        settingsRect.contains(x, y) -> settingsOpen = true
                    }
                    invalidate()
                    return true
                }

                if (r.matchFinished) {
                    if (restartRect.contains(x, y)) r.resetMatch()
                    invalidate()
                    return true
                }

                if (r.inventoryOpen) {
                    if (medkitRect.contains(x, y)) r.useMedkit()
                    else if (closeInventoryRect.contains(x, y)) r.toggleInventory()
                    invalidate()
                    return true
                }

                when {
                    inventoryRect.contains(x, y) -> r.toggleInventory()
                    weaponRect.contains(x, y) -> r.cycleWeapon()
                    settingsRect.contains(x, y) -> settingsOpen = true
                    fireRect.contains(x, y) -> {
                        firePointer = id
                        firePressed = true
                        r.requestFire()
                    }
                    reloadRect.contains(x, y) -> r.requestReload()
                    doorRect.contains(x, y) -> r.toggleDoor()
                    jumpRect.contains(x, y) -> {
                        jumpPressed = true
                        r.requestJump()
                    }
                    x < width * 0.42f && joyPointer == -1 -> {
                        joyPointer = id
                        updateJoystick(x, y, radius)
                    }
                    x >= width * 0.42f && lookPointer == -1 -> {
                        lookPointer = id
                        lastLookX = x
                    }
                }

                invalidate()
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val id = event.getPointerId(i)

                    if (id == joyPointer) {
                        updateJoystick(event.getX(i), event.getY(i), radius)
                    }

                    if (id == lookPointer) {
                        val dx = event.getX(i) - lastLookX
                        r.addLookDelta(dx / width.coerceAtLeast(1).toFloat() * 2.4f)
                        lastLookX = event.getX(i)
                    }
                }

                invalidate()
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_POINTER_UP,
            MotionEvent.ACTION_CANCEL -> {
                val cancel = event.actionMasked == MotionEvent.ACTION_CANCEL
                val i = if (cancel) 0 else event.actionIndex

                if (cancel || event.getPointerId(i) == joyPointer) {
                    joyPointer = -1
                    joyX = 0f
                    joyY = 0f
                    r.setMovement(0f, 0f)
                }

                if (cancel || event.getPointerId(i) == lookPointer) {
                    lookPointer = -1
                }

                if (cancel || event.getPointerId(i) == firePointer) {
                    firePointer = -1
                    firePressed = false
                }

                jumpPressed = false
                invalidate()
            }
        }

        return true
    }

    private fun updateJoystick(x: Float, y: Float, radius: Float) {
        val dx = x - joyCenterX
        val dy = y - joyCenterY
        val length = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val scale = if (length > radius) radius / length else 1f

        joyX = dx * scale / radius
        joyY = dy * scale / radius

        game.gameRenderer.setMovement(joyX, joyY)
    }
}
