package com.bosowski.oslark.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.bosowski.oslark.Oslark;

public class DesktopLauncher {
	public static void main (String[] arg) {
		//frames are limited to the display refresh rate unless --no-vsync is passed.
		boolean vsync = true;
		for(String a : arg){
			if(a.equals("--no-vsync")) vsync = false;
		}
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		config.setTitle("Oslark");
		config.useVsync(vsync);
		new Lwjgl3Application(new Oslark(), config);
	}
}