package com.terraformersmc.modmenu.api;

// Compile-only stub: the real interface references Minecraft's Screen, whose name differs per version.
public interface ModMenuApi {
	default ConfigScreenFactory<?> getModConfigScreenFactory() {
		return null;
	}
}
