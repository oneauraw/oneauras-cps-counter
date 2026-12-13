package lol.oneaura.cpscounter;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Mod Menu's ConfigScreenFactory.create takes Minecraft's Screen, whose class name differs between
 * 1.21.x (intermediary) and 26.x, so it is implemented with a Proxy instead of a lambda.
 */
public final class ModMenuEntry implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
			case "create" -> CpsCounter.platform().createScreen(args[0]);
			case "equals" -> proxy == args[0];
			case "hashCode" -> System.identityHashCode(proxy);
			case "toString" -> "oneaura's cps counter screen factory";
			default -> InvocationHandler.invokeDefault(proxy, method, args);
		};
		return (ConfigScreenFactory<?>) Proxy.newProxyInstance(ConfigScreenFactory.class.getClassLoader(),
				new Class<?>[]{ConfigScreenFactory.class}, handler);
	}
}
