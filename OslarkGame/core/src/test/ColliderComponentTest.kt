package test

import com.badlogic.gdx.physics.box2d.BodyDef
import com.badlogic.gdx.physics.box2d.Box2D
import com.badlogic.gdx.physics.box2d.PolygonShape
import com.badlogic.gdx.physics.box2d.Shape
import com.bosowski.oslark.components.ColliderComponent
import com.bosowski.oslark.gameObjects.GameObject
import org.junit.Test

class ColliderComponentTest {

  @Test
  fun conceptTest(){
    Box2D.init()
    val testObject = GameObject(bodyType = BodyDef.BodyType.StaticBody)
    val body = testObject.transform.body
    val collider = ColliderComponent(PolygonShape(), 0f)
    testObject.addComponent(collider)
    assert(body == testObject.transform.body)
  }
}