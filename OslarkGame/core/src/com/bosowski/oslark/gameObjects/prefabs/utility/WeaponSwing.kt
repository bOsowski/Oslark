package com.bosowski.oslark.gameObjects.prefabs.utility

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.BodyDef
import com.bosowski.oslark.Assets
import com.bosowski.oslark.components.ActionComponent
import com.bosowski.oslark.components.ActionInterface
import com.bosowski.oslark.components.TextureComponent
import com.bosowski.oslark.gameObjects.GameObject
import kotlin.math.atan2

class WeaponSwing(position: Vector2, direction: Vector2, weaponName: String = "weaponAnimeSword"): GameObject(
    position = Vector2(
        position.x + direction.x * FORWARD_OFFSET,
        position.y + direction.y * FORWARD_OFFSET + PIVOT_HEIGHT
    ),
    layer = 1,
    bodyType = BodyDef.BodyType.StaticBody
) {

  init {
    val textureComponent = TextureComponent(Assets.textures[weaponName]!!)
    textureComponent.scale = Vector2(if (direction.x < 0f) -SLASH_SCALE else SLASH_SCALE, SLASH_SCALE)
    addComponent(textureComponent)

    //the sword sprite points up, so shift its rotation so that the swing arc is centered on the attack direction.
    val baseRotation = Math.toDegrees(atan2(direction.y.toDouble(), direction.x.toDouble())).toFloat() - 90f
    //sweep clockwise when facing right so the swing always reads as an overhead chop.
    val sweepSign = if (direction.x < 0f) 1f else -1f

    var timer = 0f
    val actionComponent = ActionComponent(ActionInterface { deltaTime ->
      timer += deltaTime
      val progress = (timer / SLASH_DURATION).coerceAtMost(1f)
      //ease-out: the blade whips forward fast and decelerates into the end of the swing.
      val eased = 1f - (1f - progress) * (1f - progress) * (1f - progress)
      textureComponent.rotation = baseRotation + sweepSign * (SLASH_SWEEP * eased - SLASH_SWEEP / 2f)
      textureComponent.color = Color(1f, 1f, 1f, 1f - ((progress - FADE_START) / (1f - FADE_START)).coerceAtLeast(0f))
      if(progress >= 1f){
        destroy()
      }
    })
    addComponent(actionComponent)
    instantiate()
  }

  companion object {
    private const val SLASH_DURATION = 0.22f
    private const val SLASH_SWEEP = 150f
    private const val FADE_START = 0.45f
    private const val SLASH_SCALE = 0.6f
    private const val FORWARD_OFFSET = 0.3f
    private const val PIVOT_HEIGHT = 0.2f
  }
}