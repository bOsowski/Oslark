package com.bosowski.oslark.playerDomains

class Settings{
  companion object {
    var skipLogin = true
    val spawnTableMaze = linkedMapOf(70 to null, 20 to Pair("Imp", 300), 19 to Pair("Zombie", 250), 25 to Pair("Skeleton", 150))
    val spawnTableRooms = linkedMapOf(70 to null, 23 to Pair("Demon", 500), 20 to Pair("Imp", 300), 19 to Pair("Zombie", 250), 25 to Pair("Skeleton", 1))
  }
}