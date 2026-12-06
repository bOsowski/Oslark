package com.bosowski.oslark.gameObjects.prefabs.utility

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.BodyDef
import com.bosowski.oslark.World
import com.bosowski.oslark.components.ActionComponent
import com.bosowski.oslark.components.ActionInterface
import com.bosowski.oslark.components.CreatureComponent
import com.bosowski.oslark.components.TextureComponent
import com.bosowski.oslark.gameObjects.GameObject
import com.bosowski.oslark.gameObjects.prefabs.monsters.Monster
import kotlin.math.sqrt

class MagicMissile(position: Vector2, direction: Vector2, private val shooter: CreatureComponent): GameObject(
    position = Vector2(position.x + direction.x * SPAWN_OFFSET, position.y + direction.y * SPAWN_OFFSET + SPAWN_HEIGHT),
    layer = 1,
    bodyType = BodyDef.BodyType.StaticBody
) {

  init {
    //snapshot the direction: the caller passes a live facing vector that keeps changing as the player moves.
    val flightDirection = direction.cpy().nor()

    val textureComponent = TextureComponent(MISSILE_TEXTURE)
    textureComponent.scale = Vector2(MISSILE_SIZE, MISSILE_SIZE)
    textureComponent.origin = Vector2(0.5f, 0.5f)
    addComponent(textureComponent)

    val travelled = floatArrayOf(0f)
    val actionComponent = ActionComponent(ActionInterface { deltaTime ->
      val movement = flightDirection.cpy().scl(MISSILE_SPEED * deltaTime)
      transform.body?.setTransform(Vector2(transform.position).add(movement), 0f)
      travelled[0] += movement.len()

      for(monster in World.instance!!.gameObjects){
        if(monster !is Monster || monster.creatureComponent.currentHealth <= 0f) continue
        if(Vector2.dst(transform.position.x, transform.position.y, monster.transform.position.x, monster.transform.position.y) < HIT_RADIUS){
          hit(monster)
          destroy()
          return@ActionInterface
        }
      }

      if(travelled[0] >= MAX_RANGE){
        destroy()
      }
    })
    addComponent(actionComponent)
    instantiate()
  }

  private fun hit(monster: Monster){
    val damage = shooter.getDamage()
    ActionableText(monster.transform.position, "%.2f".format(damage), Color.GREEN).instantiate()
    if(monster.creatureComponent.currentHealth - damage <= 0f){
      shooter.currentExperience += monster.speed.toInt() + monster.creatureComponent.maxHealth.toInt()
    }
    monster.creatureComponent.takeDamage(damage, transform.position)
    World.instance!!.startHitStop()
  }

  companion object {
    private const val MISSILE_SPEED = 8f
    private const val MISSILE_SIZE = 0.35f
    private const val HIT_RADIUS = 0.5f
    private const val MAX_RANGE = 6f
    private const val SPAWN_OFFSET = 0.35f
    private const val SPAWN_HEIGHT = 0.2f

    //a soft green glow, drawn procedurally so the missile needs no dedicated art.
    private val MISSILE_TEXTURE: TextureRegion = run {
      val size = 16
      val pixmap = Pixmap(size, size, Pixmap.Format.RGBA8888)
      for(x in 0 until size){
        for(y in 0 until size){
          val dx = x - size / 2f + 0.5f
          val dy = y - size / 2f + 0.5f
          val glow = (1f - sqrt(dx * dx + dy * dy) / (size / 2f)).coerceAtLeast(0f)
          pixmap.setColor(Color(0.4f * glow * glow, glow, 0.4f * glow * glow, glow))
          pixmap.drawPixel(x, y)
        }
      }
      val region = TextureRegion(Texture(pixmap))
      pixmap.dispose()
      region
    }
  }
}