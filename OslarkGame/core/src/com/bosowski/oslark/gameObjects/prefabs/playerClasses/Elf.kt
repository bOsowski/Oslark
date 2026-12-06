package com.bosowski.oslark.gameObjects.prefabs.playerClasses

import box2dLight.PointLight
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.BodyDef
import com.badlogic.gdx.physics.box2d.PolygonShape
import com.bosowski.oslark.Assets
import com.bosowski.oslark.World
import com.bosowski.oslark.components.*
import com.bosowski.oslark.gameObjects.GameObject
import com.bosowski.oslark.gameObjects.prefabs.utility.WeaponSwing

class Elf(gender: String): GameObject(name = "player", bodyType = BodyDef.BodyType.DynamicBody) {

  init {
    val shape = PolygonShape()
    val animator = AnimatorComponent(Assets.stateAnimations["elf$gender"]!!)
    addComponent(animator)
    shape.setAsBox(0.3f, 0.125f, Vector2(0f, 0f), 0f)
    val collider = ColliderComponent(shape, 60f)
    addComponent(collider)

    val creatureComponent = CreatureComponent(
      maxHealth = 3f,
      maxEnergy = 3f,
      level = 1,
      damage = Pair(2f,3.5f),
      healthPerLevel = 1f,
      energyPerLevel = 1f,
      healthRegenPerAction = 0.5f,
      energyRegenPerAction = 0.5f,
      damagePerLevel = Pair(0.5f, 0.5f),
      actionSpeed = 0.75f

    )
    creatureComponent.attack = ActionInterface {
      if(creatureComponent.canAttack){
        WeaponSwing(transform.position, creatureComponent.facing, "weaponKnife")
        creatureComponent.attackNearbyMonsters()
      }
    }
    addComponent(creatureComponent)

    val inputComponent = InputComponent(creatureComponent = creatureComponent, speed = 5f, collider = collider)
    addComponent(inputComponent)

    val hudComponent = HUDComponent(creatureComponent)
    addComponent(hudComponent)

    val lightComponent = LightComponent()
    addComponent(lightComponent)
  }
}