package lol.oneaura.cpscounter.mc1219;

import net.minecraft.resources.ResourceLocation;

/** Mojang named this class ResourceLocation up to 1.21.10 and Identifier from 1.21.11; it's the same class at runtime. */
final class Id {
	static ResourceLocation of(String namespace, String path) {
		return ResourceLocation.fromNamespaceAndPath(namespace, path);
	}
}
