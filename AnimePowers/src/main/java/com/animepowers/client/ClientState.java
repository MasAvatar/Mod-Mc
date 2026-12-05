package com.animepowers.client;

import com.animepowers.power.PowerType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** All client-only mutable state. */
public final class ClientState {
    public static int selected = 0;
    public static final long[] cooldownEnd = new long[PowerType.values().length];
    public static final int[] cooldownTotal = new int[PowerType.values().length];

    public static int shakeTicks, shakeTotal;
    public static float shakeAmp;

    public static int flashTicks, flashTotal, flashColor;

    /** player uuid -> {pose id, end game time} */
    public static final Map<UUID, long[]> POSES = new HashMap<>();

    public static boolean shaderOn;
    public static int invertTicks;

    public static void reset() {
        shakeTicks = 0;
        flashTicks = 0;
        invertTicks = 0;
        POSES.clear();
        for (int i = 0; i < cooldownEnd.length; i++) cooldownEnd[i] = 0;
    }

    private ClientState() {}
}
