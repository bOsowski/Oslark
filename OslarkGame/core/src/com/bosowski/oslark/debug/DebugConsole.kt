package com.bosowski.oslark.debug

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ScreenUtils
import com.bosowski.oslark.World
import com.bosowski.oslark.components.CreatureComponent
import com.bosowski.oslark.gameObjects.prefabs.monsters.Monster
import com.bosowski.oslark.screens.CharacterSelectionScreen

//file-based debug console: commands are written to oslark_cmd.txt (consumed and cleared
//each poll) and results are appended to oslark_out.txt.
object DebugConsole {
  //lazy: the desktop launcher touches this object before Gdx is initialized.
  private val cmdFile by lazy { Gdx.files.external("oslark_cmd.txt") }
  private val outFile by lazy { Gdx.files.external("oslark_out.txt") }

  val moveDirection = Vector2()
  var moveTimer = 0f
  private var attackRequested = false
  var characterSelection: CharacterSelectionScreen? = null

  fun poll(deltaTime: Float) {
    if(moveTimer > 0f){
      moveTimer -= deltaTime
      if(moveTimer <= 0f){
        stopMoving()
      }
    }

    if(!cmdFile.exists()) return
    val content = cmdFile.readString().trim()
    if(content.isEmpty()) return
    cmdFile.writeString("", false)

    val results = StringBuilder()
    for(rawLine in content.lines()){
      val line = rawLine.trim()
      if(line.isEmpty()) continue
      results.append(execute(line)).append("\n")
    }
    outFile.writeString(results.toString(), false)
  }

  fun requestAttack(){
    attackRequested = true
  }

  fun consumeAttack(): Boolean {
    val requested = attackRequested
    attackRequested = false
    return requested
  }

  fun stopMoving(){
    moveDirection.set(Vector2.Zero)
    moveTimer = 0f
  }

  fun takeScreenshot(): String {
    return try {
      captureScreenshot()
      "ok (framebuffer)"
    } catch (e: Exception){
      //a failing screenshot must never take the game loop down with it.
      "screenshot failed: ${e.message}"
    }
  }

  fun captureScreenshot(){
    val pixmap = ScreenUtils.getFrameBufferPixmap(0, 0, Gdx.graphics.backBufferWidth, Gdx.graphics.backBufferHeight)
    //framebuffer reads are bottom-up in OpenGL, flip so the PNG is right side up.
    val flipped = Pixmap(pixmap.width, pixmap.height, pixmap.format)
    for(y in 0 until pixmap.height){
      for(x in 0 until pixmap.width){
        flipped.drawPixel(x, pixmap.height - 1 - y, pixmap.getPixel(x, y))
      }
    }
    pixmap.dispose()
    PixmapIO.writePNG(Gdx.files.external("OslarkScreenshot.png"), flipped)
    flipped.dispose()
  }

  private fun execute(command: String): String {
    val parts = command.split(" ")
    return when(parts[0]){
      "screenshot" -> takeScreenshot()
      "move" -> {
        val direction = when(parts.getOrNull(1)){
          "up" -> Vector2(0f, 1f)
          "down" -> Vector2(0f, -1f)
          "left" -> Vector2(-1f, 0f)
          "right" -> Vector2(1f, 0f)
          else -> return "usage: move up|down|left|right [seconds]"
        }
        moveDirection.set(direction)
        moveTimer = parts.getOrNull(2)?.toFloatOrNull() ?: 1f
        "moving ${parts[1]} for ${moveTimer}s"
      }
      "stop" -> {
        stopMoving()
        "ok"
      }
      "attack" -> {
        requestAttack()
        "ok"
      }
      "info" -> info()
      "select" -> {
        val screen = characterSelection
        if(screen == null){
          "no character selection screen"
        } else if(screen.pickCharacter(parts.getOrNull(1) ?: "")){
          "picked ${parts.getOrNull(1)}"
        } else {
          "no such character: ${parts.getOrNull(1)}"
        }
      }
      "enter" -> characterSelection?.enterWorld() ?: "no character selection screen"
      else -> "unknown command: $command"
    }
  }

  private fun info(): String {
    val world = World.instance ?: return "no world"
    if(!world.hasPlayer) return "no player yet"
    val player = world.player
    val creature = player.getComponent("CreatureComponent") as? CreatureComponent ?: return "no creature component"
    val sb = StringBuilder()
    sb.append("player=").append(world.playerName)
      .append(" class=").append(player.javaClass.simpleName)
      .append(" hp=").append(creature.currentHealth).append("/").append(creature.maxHealth)
      .append(" energy=").append(creature.currentEnergy)
      .append(" level=").append(creature.level)
      .append(" pos=").append(player.transform.position.x).append(",").append(player.transform.position.y)
      .append(" facing=").append(creature.facing.x).append(",").append(creature.facing.y)

    val monsters = world.gameObjects.filterIsInstance<Monster>()
      .filter { it.creatureComponent.currentHealth > 0f }
      .sortedBy { Vector2.dst(it.transform.position.x, it.transform.position.y, player.transform.position.x, player.transform.position.y) }
    sb.append(" monsters=").append(monsters.size)
    for(monster in monsters.take(5)){
      sb.append("\n  ").append(monster.javaClass.simpleName)
        .append(" hp=").append(monster.creatureComponent.currentHealth)
        .append(" dist=").append(String.format("%.2f", Vector2.dst(monster.transform.position.x, monster.transform.position.y, player.transform.position.x, player.transform.position.y)))
        .append(" pos=").append(monster.transform.position.x).append(",").append(monster.transform.position.y)
    }
    return sb.toString()
  }
}