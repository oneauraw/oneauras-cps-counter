package lol.oneaura.cpscounter.mc1219;

import net.minecraft.resources.Identifier;

/** Mojang named this class ResourceLocation up to 1.21.10 and Identifier from 1.21.11; it's the same class at runtime. */
final class Id {
	static Identifier of(String namespace, String path) {
		return Identifier.fromNamespaceAndPath(namespace, path);
	}
}
