package com.bosowski.oslark.gameObjects.prefabs.playerClasses

import box2dLight.PointLight
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.BodyDef
import com.badlogic.gdx.physics.box2d.PolygonShape
import com.bosowski.oslark.Assets
import com.bosowski.oslark.World
import com.bosowski.oslark.components.*
import com.bosowski.oslark.gameObjects.GameObject
import com.bosowski.oslark.gameObjects.prefabs.utility.MagicMissile

class Wizard(gender: String): GameObject(name = "player", bodyType = BodyDef.BodyType.DynamicBody) {

  init {
    val shape = PolygonShape()
    val animator = AnimatorComponent(Assets.stateAnimations["wizard$gender"]!!)
    addComponent(animator)
    shape.setAsBox(0.3f, 0.125f, Vector2(0f, 0f), 0f)
    val collider = ColliderComponent(shape, 40f)
    addComponent(collider)

    val creatureComponent = CreatureComponent(
      maxHealth = 4f,
      maxEnergy = 4f,
      level = 1,
      damage = Pair(0f,7f),
      healthPerLevel = 1f,
      energyPerLevel = 1f,
      healthRegenPerAction = 1f,
      energyRegenPerAction = 1f,
      damagePerLevel = Pair(0.25f, 1.5f),
      actionSpeed = 1.5f
    )
    creatureComponent.attack = ActionInterface {
      if(creatureComponent.canAttack){
        MagicMissile(transform.position, creatureComponent.facing, creatureComponent)
        creatureComponent.canAttack = false
      }
    }
    addComponent(creatureComponent)

    val inputComponent = InputComponent(creatureComponent = creatureComponent, speed = 4f, collider = collider)
    addComponent(inputComponent)

    val hudComponent = HUDComponent(creatureComponent)
    addComponent(hudComponent)

    val lightComponent = LightComponent()
    addComponent(lightComponent)
  }
}