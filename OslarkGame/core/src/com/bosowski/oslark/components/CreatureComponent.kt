package com.bosowski.oslark.components

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.BodyDef
import com.bosowski.oslark.Assets
import com.bosowski.oslark.World
import com.bosowski.oslark.gameObjects.GameObject
import com.bosowski.oslark.gameObjects.prefabs.monsters.Monster
import com.bosowski.oslark.gameObjects.prefabs.utility.ActionableText
import com.bosowski.oslark.managers.GameRenderer
import com.bosowski.oslark.utils.Util

class CreatureComponent : AbstractComponent {

  var maxEnergy: Float = 0f
    set(value) {
      field = value
      currentEnergy = field
    }
  var currentEnergy: Float = 0f
    set(value) {
      field = when {
        value < 0 -> 0f

        value > maxEnergy -> maxEnergy
        else -> value
      }

      updateHUDComponent()
    }

  var maxHealth: Float = 0f
    set(value) {
      field = value
      currentHealth = field
    }

  var currentHealth: Float = 0f
    set(value) {
      field = when {
        value < 0 -> {
          die()
          0f
        }
        value > maxHealth -> maxHealth
        else -> value
      }

      updateHUDComponent()
    }

  var timer:Float = 0f
  var hurtTimer = 0f
  private var wasHurt = false

  var level: Int = 1
  set(value) {
    if(value > 0){
      field = value
    }
  }

  private val experienceForSecondLevel:Int = 25
  var experienceToNextLevel: Int = experienceForSecondLevel
  var currentExperience: Int = 0
    set(value) {
      val expText = ActionableText(owner!!.transform.position, "+${value-field}exp!", Color.WHITE)
      field = value
      expText.instantiate()
      if(currentExperience >= experienceToNextLevel){
        level++
        maxHealth += healthPerLevel
        maxEnergy += energyPerLevel
        damage = Pair(damage.first+damagePerLevel.first, damage.second + damagePerLevel.second)
        currentHealth = maxHealth

        val levelUpText = ActionableText(owner!!.transform.position, "Leveled up to $level!", Color.WHITE)
        levelUpText.instantiate()
        experienceToNextLevel = experienceForSecondLevel * Math.pow(level.toDouble(), 2.toDouble()).toInt()
      }
    }

  var damage: Pair<Float, Float> = Pair(0f, 0f)
  var facing: Vector2 = Vector2(1f, 0f)
  var attack: ActionInterface? = null
  var additionalBehaviours: ArrayList<ActionInterface> = ArrayList()
  var canAttack = true
  var actionSpeed: Float = 1f


  var damagePerLevel: Pair<Float, Float> = Pair(0f, 0f)
    private set
  var healthPerLevel: Float = 0f
    private set
  var energyPerLevel: Float = 0f
    private set
  var onDeathAction: ActionInterface? = null

  var healthRegenPerAction: Float = 0f
  var energyRegenPerAction: Float = 0f

  // min/max damage
  constructor(maxHealth: Float,
              maxEnergy: Float = 0f,
              level: Int = 1,
              damage: Pair<Float, Float> = Pair(1f, 1f),
              attack: ActionInterface? = null,
              actionSpeed:Float = 1f,
              damagePerLevel: Pair<Float, Float> = Pair(0f, 0f),
              healthPerLevel: Float = 0f,
              energyPerLevel: Float = 0f,
              energyRegenPerAction: Float = 0f,
              healthRegenPerAction: Float = 0f

  ) : super() {
    this.maxHealth = maxHealth
    this.level = level
    this.damage = damage
    this.attack = attack
    this.currentHealth = maxHealth
    this.actionSpeed = actionSpeed
    this.damagePerLevel = damagePerLevel
    this.healthPerLevel = healthPerLevel
    this.maxEnergy = maxEnergy
    this.currentEnergy = maxEnergy
    this.energyPerLevel = energyPerLevel
    this.healthRegenPerAction = healthRegenPerAction
    this.energyRegenPerAction = energyRegenPerAction
  }

  override fun start() {
  }

  override fun update(deltaTime: Float) {
    //perform an attack each second if the owner is a monster.
    timer += deltaTime

    if(hurtTimer > 0f){
      hurtTimer -= deltaTime
      owner?.getTextureComponent()?.color = HURT_COLOR
    } else if(wasHurt){
      owner?.getTextureComponent()?.color = Color.WHITE
      wasHurt = false
    }
    if(timer >= actionSpeed){
      canAttack = true

      //regenerate resources
      currentHealth = (currentHealth + healthRegenPerAction).coerceAtMost(maxHealth)
      currentEnergy = (currentEnergy + energyRegenPerAction).coerceAtMost(maxEnergy)

      timer = 0f
    }

    additionalBehaviours.forEach {
      it.perform(deltaTime)
    }

    if(owner is Monster && canAttack){
      attack?.perform(deltaTime)
    }
  }

  override fun render(batch: SpriteBatch) {
    val gameObject = owner ?: return
    if(gameObject !is Monster || currentHealth <= 0f) return

    val fraction = (currentHealth / maxHealth).coerceIn(0f, 1f)
    val width = 0.5f
    val x = gameObject.transform.position.x - width / 2f
    val y = gameObject.transform.position.y + 1.05f

    val previousProjection = Matrix4(batch.projectionMatrix)
    batch.projectionMatrix = GameRenderer.camera.combined
    batch.draw(WHITE_PIXEL, x, y, width, 0.05f)
    batch.color = if(fraction > 0.5f) Color.GREEN else if(fraction > 0.25f) Color.YELLOW else Color.RED
    batch.draw(WHITE_PIXEL, x, y, width * fraction, 0.05f)
    batch.color = Color.WHITE
    batch.projectionMatrix = previousProjection
  }

  override fun destroy() {

  }

  fun die(){
    val death = GameObject(position = owner!!.transform.position, layer = 1, name = "death", bodyType = BodyDef.BodyType.KinematicBody)
    val animationComponent = AnimationComponent(Assets.animations["death"]!!)
    death.addComponent(animationComponent)
    death.transform.body?.setLinearVelocity(0f,2f)
    var timer = 0f
    val actionComponent = ActionComponent(ActionInterface { deltaTime ->
      timer += deltaTime
      if(timer >= 0.5f){
        death.destroy()
      }
    })
    death.addComponent(actionComponent)
    death.instantiate()
    owner!!.destroy()
    onDeathAction?.perform(0f)
  }

  fun getDamage(): Float{
    return Util.randomFloat(World.instance!!.random, damage.first, damage.second)
  }

  fun attackNearbyMonsters(){
    if(!canAttack) return

    var hitSomething = false
    for(monster in World.instance!!.gameObjects){
      if(monster !is Monster) continue

      val toMonster = Vector2(monster.transform.position).sub(owner!!.transform.position)
      val distance = toMonster.len()
      //monsters right on top of the owner get hit regardless of facing.
      if(distance < ATTACK_RANGE && (distance < POINT_BLANK_RANGE || toMonster.dot(facing) > 0f)){
        val damage = getDamage()
        ActionableText(monster.transform.position, "%.2f".format(damage), Color.GREEN).instantiate()
        if(monster.creatureComponent.currentHealth - damage <= 0f){
          currentExperience += monster.speed.toInt() + monster.creatureComponent.maxHealth.toInt()
        }
        monster.creatureComponent.takeDamage(damage, owner!!.transform.position)
        hitSomething = true
      }
    }

    if(hitSomething){
      lungeTowards(Vector2(owner!!.transform.position).add(facing))
      World.instance!!.startHitStop()
    }
    //the swing is spent even if it connects with nothing.
    canAttack = false
  }

  fun takeDamage(amount: Float, attackerPosition: Vector2? = null){
    hurtTimer = HURT_DURATION
    wasHurt = true

    if(attackerPosition != null){
      val knockback = Vector2(owner!!.transform.position).sub(attackerPosition)
      if(knockback.len2() > 0.0001f){
        shiftBody(knockback.nor().scl(KNOCKBACK_DISTANCE))
      }
    }

    if(owner!!.name == "player"){
      GameRenderer.startShake()
      World.instance!!.startHitStop()
    }

    currentHealth -= amount
  }

  fun lungeTowards(target: Vector2){
    val direction = Vector2(target).sub(owner!!.transform.position)
    if(direction.len2() > 0.0001f){
      shiftBody(direction.nor().scl(LUNGE_DISTANCE))
    }
  }

  private fun shiftBody(offset: Vector2){
    val body = owner!!.transform.body ?: return
    val target = Vector2(body.position).add(offset)
    //setTransform is an unchecked teleport: without this, knockback and lunges tunnel through
    //wall edges and shove the owner into the void outside the dungeon.
    if(!(World.instance?.dungeon?.isWalkable(target.x, target.y) ?: true)) return
    body.setTransform(target, body.angle)
  }

  fun updateHUDComponent(){
    if(owner != null && owner!!.getComponent("HUDComponent") != null){
      val hudComponent = owner!!.getComponent("HUDComponent") as HUDComponent
      hudComponent.updateHud()
    }
  }

  companion object {
    private const val ATTACK_RANGE = 1.0f
    private const val POINT_BLANK_RANGE = 0.4f
    private const val HURT_DURATION = 0.2f
    private const val KNOCKBACK_DISTANCE = 0.2f
    private const val LUNGE_DISTANCE = 0.15f
    private val HURT_COLOR = Color(1f, 0.25f, 0.25f, 1f)

    private val WHITE_PIXEL: TextureRegion = run {
      val pixmap = Pixmap(1, 1, Pixmap.Format.RGBA8888)
      pixmap.setColor(Color.WHITE)
      pixmap.drawPixel(0, 0)
      val region = TextureRegion(Texture(pixmap))
      pixmap.dispose()
      region
    }
  }
}

private fun GameObject.getTextureComponent(): TextureComponent? {
  return getComponents().firstOrNull { it is TextureComponent } as? TextureComponent
}