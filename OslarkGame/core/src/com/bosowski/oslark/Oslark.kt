package com.bosowski.oslark

import com.badlogic.gdx.Application
import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.assets.AssetManager
import com.bosowski.oslark.playerDomains.Settings
import com.bosowski.oslark.screens.CharacterSelectionScreen
import com.bosowski.oslark.screens.LoginScreen


class Oslark : Game() {

  override fun create() {
    // Set Libgdx log level
    Gdx.app.logLevel = Application.LOG_DEBUG

    // Load assets
    Assets.init(AssetManager())

    setScreen(if (Settings.skipLogin) CharacterSelectionScreen(this) else LoginScreen(this))



//    val demon = Demon(position = Vector2(1f,1f))
//    demon.instantiate()
  }
}
