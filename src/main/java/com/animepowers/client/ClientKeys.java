package com.animepowers.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ClientKeys {
    public static final String CATEGORY = "key.categories.animepowers";
    public static final KeyMapping OPEN = new KeyMapping("key.animepowers.open_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping USE = new KeyMapping("key.animepowers.use_power", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping NEXT = new KeyMapping("key.animepowers.next_power", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);

    private ClientKeys() {}
}
