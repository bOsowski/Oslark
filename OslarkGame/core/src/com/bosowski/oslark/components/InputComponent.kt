package com.bosowski.oslark.components

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.bosowski.oslark.World
import com.bosowski.oslark.debug.DebugConsole
import com.bosowski.oslark.enums.Direction
import com.bosowski.oslark.enums.State
import com.bosowski.oslark.generation.Dungeon
import com.bosowski.oslark.managers.GameRenderer
import com.bosowski.oslark.managers.NetworkManager


class InputComponent(private val speed: Float, var creatureComponent: CreatureComponent, var collider: ColliderComponent): AbstractComponent(){

  var healTimer = 0f

  override fun start() {}

  override fun update(deltaTime: Float) {
    healTimer += deltaTime

    if (creatureComponent.currentHealth <= 0) return

    if(Gdx.input.isKeyJustPressed(Input.Keys.SPACE) || DebugConsole.consumeAttack()){
      creatureComponent.attack?.perform(deltaTime)
    }

    val virtualMovement = DebugConsole.moveDirection
    if(virtualMovement.len2() > 0f){
      creatureComponent.facing = virtualMovement.cpy().nor()
    } else {
      val facingDirection = Vector2.Zero
      if(Gdx.input.isKeyPressed(Input.Keys.UP)) facingDirection.y += 1
      if(Gdx.input.isKeyPressed(Input.Keys.DOWN)) facingDirection.y -= 1
      if(Gdx.input.isKeyPressed(Input.Keys.RIGHT)) facingDirection.x += 1
      if(Gdx.input.isKeyPressed(Input.Keys.LEFT)) facingDirection.x -= 1
      if(facingDirection.len2() > 0f) creatureComponent.facing = facingDirection.nor()
    }

    owner!!.transform.body?.linearVelocity = Vector2()
    if(virtualMovement.len2() > 0f){
      collider.move(virtualMovement, speed)
      return
    }
    //move owner!! UP
    if(Gdx.input.isKeyPressed(Input.Keys.UP)) collider.move(Direction.UP.value, speed)
    //move owner!! DOWN
    if(Gdx.input.isKeyPressed(Input.Keys.DOWN)) collider.move(Direction.DOWN.value, speed)
    //move owner!! RIGHT
    if(Gdx.input.isKeyPressed(Input.Keys.RIGHT)) collider.move(Direction.RIGHT.value, speed)
    //move owner!! LEFT
    if(Gdx.input.isKeyPressed(Input.Keys.LEFT)) collider.move(Direction.LEFT.value, speed)

    //DIAGONAL movement
    if(Gdx.input.isKeyPressed(Input.Keys.LEFT) && Gdx.input.isKeyPressed(Input.Keys.UP)) collider.move(Vector2(Direction.LEFT.value).add(Direction.UP.value), speed)
    if(Gdx.input.isKeyPressed(Input.Keys.LEFT) && Gdx.input.isKeyPressed(Input.Keys.DOWN)) collider.move(Vector2(Direction.LEFT.value).add(Direction.DOWN.value), speed)
    if(Gdx.input.isKeyPressed(Input.Keys.RIGHT) && Gdx.input.isKeyPressed(Input.Keys.UP)) collider.move(Vector2(Direction.RIGHT.value).add(Direction.UP.value), speed)
    if(Gdx.input.isKeyPressed(Input.Keys.RIGHT) && Gdx.input.isKeyPressed(Input.Keys.DOWN)) collider.move(Vector2(Direction.RIGHT.value).add(Direction.DOWN.value), speed)

    //If the player is going diagonal, adjust the velocity.
    if(owner!!.transform.body?.linearVelocity!!.x != 0f && owner!!.transform.body?.linearVelocity!!.y != 0f){
      owner!!.transform.body?.linearVelocity = Vector2(owner!!.transform.body?.linearVelocity!!.x/1.5f, owner!!.transform.body?.linearVelocity!!.y/1.5f)
    }


    //other inputs --- >
    if(Gdx.input.isKeyPressed(Input.Keys.ENTER)){
      World.instance!!.createDungeon()
    }

    if(Gdx.input.isKeyPressed(Input.Keys.Q) && creatureComponent.currentEnergy >= 1 && healTimer >= creatureComponent.actionSpeed){
      creatureComponent.currentHealth += 1
      creatureComponent.currentEnergy -= 1
      healTimer = 0f
    }

    if(Gdx.input.isKeyPressed(Input.Keys.L)){
      NetworkManager.instance.addScore(score=(World.instance!!.player.getComponent("HUDComponent") as HUDComponent).score, seed = World.instance!!.seed, characterName = World.instance!!.playerName!!)
    }

    if(Gdx.input.isKeyPressed(Input.Keys.O)){
      GameRenderer.debugView = !GameRenderer.debugView
    }
  }

  override fun render(batch: SpriteBatch) {
    GameRenderer.camera.position.set(Vector3(owner!!.transform.position.x, owner!!.transform.position.y, 0f))
    GameRenderer.camera.update()
    GameRenderer.uiCamera.position.set(Vector3(owner!!.transform.position.x*35, owner!!.transform.position.y*60, 0f))
    GameRenderer.uiCamera.update()
  }

  override fun destroy() {}
}