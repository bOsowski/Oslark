package com.bosowski.oslark.gameObjects.prefabs.utility

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.BodyDef
import com.bosowski.oslark.Assets
import com.bosowski.oslark.components.ActionComponent
import com.bosowski.oslark.components.ActionInterface
import com.bosowski.oslark.components.TextureComponent
import com.bosowski.oslark.gameObjects.GameObject
import kotlin.math.atan2

class SwordSlash(position: Vector2, direction: Vector2): GameObject(position = position, layer = 1, bodyType = BodyDef.BodyType.KinematicBody) {

  init {
    val textureComponent = TextureComponent(Assets.textures["weaponAnimeSword"]!!)
    textureComponent.scale = Vector2(0.6f, 0.6f)
    addComponent(textureComponent)

    //the sword sprite points up, so shift its rotation so that the swing arc is centered on the attack direction.
    val baseRotation = Math.toDegrees(atan2(direction.y.toDouble(), direction.x.toDouble())).toFloat() - 90f

    var timer = 0f
    val actionComponent = ActionComponent(ActionInterface { deltaTime ->
      timer += deltaTime
      textureComponent.rotation = baseRotation - SLASH_SWEEP / 2f + SLASH_SWEEP * timer / SLASH_DURATION
      if(timer >= SLASH_DURATION){
        destroy()
      }
    })
    addComponent(actionComponent)
    instantiate()
  }

  companion object {
    private const val SLASH_DURATION = 0.2f
    private const val SLASH_SWEEP = 160f
  }
}