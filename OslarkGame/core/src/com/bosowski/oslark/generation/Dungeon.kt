package com.bosowski.oslark.generation

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.bosowski.oslark.World
import com.bosowski.oslark.components.HUDComponent
import com.bosowski.oslark.components.TextureComponent
import com.bosowski.oslark.gameObjects.prefabs.monsters.Monster
import com.bosowski.oslark.managers.NetworkManager
import com.bosowski.oslark.playerDomains.Settings
import com.bosowski.oslark.screens.GameScreen
import com.bosowski.oslark.utils.Util
import java.util.ArrayList
import java.util.Random

class Dungeon(private val bounds: Rectangle, private val minRoomSize: Int, private val maxRoomSize: Int, private val roomCreationAttempts: Int) : Generation{

  val TAG = Dungeon::class.java.name

  val dungeonCells = HashMap<Vector2, DungeonCell>()
  var levelCompleted = false
  private val dungeonRooms = ArrayList<DungeonRoom>()
  private var maze: Maze? = null
  private var creationAttempts = 0
  private val random: Random = World.instance!!.random
  var gameScreen: GameScreen? = null

  private lateinit var playerSpawnPosition: Vector2
  val spawnedMonsters = ArrayList<Monster>()
  var killedMonsters = 0
    set(value) {
      field = value
      //End game logic
      if(field == spawnedMonsters.size && !levelCompleted){
        levelCompleted = true
        val score = (World.instance!!.player.getComponent("HUDComponent") as HUDComponent).score
        NetworkManager.instance.addScore(score= score, seed = World.instance!!.seed, characterName = World.instance!!.playerName!!)
        gameScreen!!.scoreLabel.setText("You have completed the level with a score of $score!")
        World.instance!!.rayHandler.setAmbientLight(1f)
      }
    }

  var nodeIndex: Int = 0
    get() {
      field++
      return field
    }

  init{
    while(!create())
    Gdx.app.log( TAG,"The maze has been successfully created after $creationAttempts attempts.")
  }

  private fun create() : Boolean{
    creationAttempts++
    clear()
    createRooms()
    createMazes()
    shrinkMazes()
    removeIsolatedRooms()

    if(findIsolatedAreas() > 1){
      Gdx.app.log( TAG,"An isolated area has been found.")
      return false
    }
    else if(dungeonCells.isEmpty()){
      Gdx.app.log( TAG,"No cells exist in the dungeon.")
      return false
    }

    createWallsAndInstantiate()

    //the player spawn is picked before spawning monsters so they can be kept away from it.
    playerSpawnPosition = dungeonCells.keys.first()
    dungeonCells.keys.forEach {
      if(playerSpawnPosition.x > it.x){
        playerSpawnPosition = it
      }
    }

    while(spawnedMonsters.isEmpty()){
      spawnMonsters()
    }

    World.instance!!.player.transform.body!!.setTransform(Vector2(playerSpawnPosition.x, playerSpawnPosition.y + 0.25f), 0f)
    return true
  }

  companion object {
    //monsters must not spawn right on top of the player.
    private const val MIN_SPAWN_DISTANCE = 3f
  }

  fun spawnMonsters(){
    var totalSpawnRate = 0
    var highestMonsterLevel = 0
    Settings.spawnTableMaze.forEach {
      totalSpawnRate += it.key
      if(it.value != null && highestMonsterLevel < it.value!!.second){
        highestMonsterLevel = it.value!!.second
      }
    }

    var lowestX = Float.MAX_VALUE
    var highestX = Float.MIN_VALUE
    dungeonCells.keys.forEach{
      if (lowestX > it.x) lowestX = it.x
      if (highestX < it.x) highestX = it.x
    }

    //spawn monsters in maze. Make sure the monster is 1x1.
    maze!!.cells.values.forEach { it ->
      if(Vector2.dst(it.cell.transform.position.x, it.cell.transform.position.y, playerSpawnPosition.x, playerSpawnPosition.y) < MIN_SPAWN_DISTANCE) return@forEach
      val rand = Util.randomInt(random, 0, totalSpawnRate)
      val cellDifficulty = Util.map(it.cell.transform.position.x, lowestX, highestX, 0f, highestMonsterLevel.toFloat())
      var canSpawnMonster = false
      for(pair in Settings.spawnTableMaze){
        if(pair.value != null && pair.value!!.second <= cellDifficulty + 1){
          canSpawnMonster = true
        }
        if(canSpawnMonster && rand <= pair.key){
          val position = it.cell.transform.position.sub(-0f, -0.25f)
          val kClass = Class.forName("com.bosowski.oslark.gameObjects.prefabs.monsters.${pair.value!!.first}").kotlin
          val monster = kClass.constructors.first().call(position) as Monster
          monster.instantiate()
          spawnedMonsters.add(monster)
          break
        }
        else if(canSpawnMonster){
          break
        }
      }
    }

    totalSpawnRate = 0
    highestMonsterLevel = 0

    Settings.spawnTableRooms.forEach {
      totalSpawnRate += it.key
      if(it.value != null && highestMonsterLevel < it.value!!.second){
        highestMonsterLevel = it.value!!.second
      }
    }

    lowestX = Float.MAX_VALUE
    highestX = Float.MIN_VALUE
    dungeonRooms.forEach{
      if (lowestX > it.cells.keys.first().x) lowestX = it.cells.keys.first().x
      if (highestX < it.cells.keys.first().x) highestX = it.cells.keys.first().x
    }

    dungeonRooms.forEach { room ->
      val roomDifficulty = Util.map(room.cells.keys.first().x, lowestX, highestX, 0f, highestMonsterLevel.toFloat()) //(it.cell.transform.position.y - lowestY) / (highestMonsterLevel-1)) + 1

      room.cells.forEach{ cell_k, cell_v ->
        if(Vector2.dst(cell_k.x, cell_k.y, playerSpawnPosition.x, playerSpawnPosition.y) < MIN_SPAWN_DISTANCE) return@forEach
        val rand = Util.randomInt(random, 0, totalSpawnRate)
        var canSpawnMonster = false
        for(pair in Settings.spawnTableRooms){
          if(pair.value != null && pair.value!!.second <= roomDifficulty + 1){
            canSpawnMonster = true
          }
          if(canSpawnMonster && rand <= pair.key) {
            val position = cell_k.sub(-0f, -0.25f)
            val kClass = Class.forName("com.bosowski.oslark.gameObjects.prefabs.monsters.${pair.value!!.first}").kotlin
            val monster = kClass.constructors.first().call(position) as Monster
            monster.instantiate()
            spawnedMonsters.add(monster)
            break
          }
          else if(canSpawnMonster){
            break
          }
        }
      }
    }
  }

  override fun clear() {
    for (cell in dungeonCells.values) {
      cell.clear()
    }
    spawnedMonsters.forEach{
      it.destroy()
    }

    maze?.clear()
    dungeonRooms.clear()
    dungeonCells.clear()
    spawnedMonsters.clear()
  }

  private fun colourMazeCells(){
    maze!!.cells.forEach{
      (it.value.cell.getComponent(TextureComponent::class.java.simpleName) as TextureComponent?)?.color = Color.FIREBRICK
    }
  }

  fun isWalkable(x: Float, y: Float): Boolean {
    //A cell (cx, cy) covers x in [cx - 0.3, cx + 0.5) and y in [cy, cy + 1); the left wall sits
    //0.3 into the cell, and walls only exist where no neighbouring cell does, so a position whose
    //cell is missing from the map is always wall or void.
    return dungeonCells.containsKey(Vector2(MathUtils.floor(x + 0.3f).toFloat(), MathUtils.floor(y).toFloat()))
  }

  private fun colourRooms(){
    val colors = listOf(Color.RED, Color.BLUE, Color.GOLD, Color.GRAY, Color.PURPLE)
    var index = 0
    dungeonRooms.forEach {room ->
      val color = colors[index]
      if(index < colors.size -1){
        index++
      }
      else{
        index = 0
      }
      room.cells.forEach { cell_k, cell_v ->
        cell_v.cell.getComponents().forEach {
          if(it is TextureComponent){
            it.color = color
          }
        }
      }
    }
  }

  private fun createRooms() {
    Gdx.app.log(TAG, "Creating rooms..")
    for (i in 0 until roomCreationAttempts) {
      val room = DungeonRoom(minRoomSize, maxRoomSize, bounds, dungeonRooms, random, this)
      if (room.create()) {
        dungeonRooms.add(room)
        dungeonCells.putAll(room.cells)
      }
    }
    Gdx.app.log(TAG, "Finished creating rooms.")
  }

  private fun createMazes() {
    //Gdx.app.log(TAG, "Creating mazes..")
    maze = Maze(bounds, dungeonRooms, random, this)
    maze!!.create()
    dungeonCells.putAll(maze!!.cells)
    //Gdx.app.log(TAG, "Finished creating mazes.")
  }

  private fun shrinkMazes() {
    Gdx.app.log(TAG, "Shrinking mazes..")
    var entryIterator: MutableIterator<Any>
    var deletedAny = true
    while (deletedAny) {
      entryIterator = maze!!.cells.entries.iterator()
      deletedAny = false
      while (entryIterator.hasNext()) {
        val entry = entryIterator.next()
        if (entry.value.getNeighbours(dungeonCells).size <= 1) {
          dungeonCells.remove(entry.key)
          entryIterator.remove()
          deletedAny = true
        }
      }
    }
    Gdx.app.log(TAG, "Finished shrinking mazes..")
  }

  private fun removeIsolatedRooms() {
    Gdx.app.log(TAG, "Removing isolated rooms..")
    val iter = dungeonRooms.iterator()
    while (iter.hasNext()) {
      val room = iter.next()
      if (room.isIsolated(dungeonCells)) {
        for (cell in room.cells.keys) {
          dungeonCells.remove(cell)
        }
        room.clear()
        iter.remove()
      }
    }
    Gdx.app.log(TAG, "Finished removing isolated rooms..")
  }

  private fun createWallsAndInstantiate() {
    //Gdx.app.log(TAG, "Creating walls and instantiating..")
    for (cell in dungeonCells.values) {
      cell.setUpWalls(dungeonCells)
      cell.instantiate()
    }
    //Gdx.app.log(TAG, "Finished creating walls and instantiating..")
  }

  private fun findIsolatedAreas(): Int{
    Gdx.app.log(TAG, "Joining isolated areas..")
    val allCells: HashMap<Vector2, DungeonCell> = HashMap()
    val clusters: ArrayList<ArrayList<DungeonCell>> = ArrayList()
    val visitedCells: ArrayList<DungeonCell> = ArrayList()

    allCells.putAll(dungeonCells)

    fun getCluster(neighbors: ArrayList<DungeonCell>): ArrayList<DungeonCell>{
      for(i in 0 until neighbors.size) {
        if(!visitedCells.contains(neighbors[i])){
          visitedCells.add(neighbors[i])
          allCells.remove(neighbors[i].cell.transform.position)
          neighbors.addAll(getCluster(neighbors[i].getNeighbours(allCells)))
        }
      }
      return neighbors
    }

    while(!allCells.isEmpty()){
      val firstCell = allCells.values.first()
      val neighbours = firstCell.getNeighbours(allCells)
      neighbours.add(firstCell)
      clusters.add(getCluster(neighbours))
      visitedCells.clear()
    }

    Gdx.app.log(TAG, "Finished calculating isolated areas.. amount of isolated areas = ${clusters.size}")
    return clusters.size
  }
}