package com.tico.emotes.client;

/** Ajustes de um trail. Cada trail guarda os seus. */
public class TrailStyle {
    public float hue1 = .76f, hue2 = .58f;
    public float length = 1.0f;   // segundos
    public float width = 0.6f;    // blocos
    public float alpha = 0.8f;
    public float speed = 1.0f;

    public static TrailStyle of(int trail) {
        return EmoteConfig.get().trails.computeIfAbsent(Pvp.TRAILS[trail], k -> {
            TrailStyle s = new TrailStyle();
            if (trail == 3) { s.hue1 = .13f; s.hue2 = 0f; }
            if (trail == 4) { s.hue1 = .55f; s.hue2 = .62f; }
            if (trail == 5) { s.hue1 = .15f; s.hue2 = .10f; }
            return s;
        });
    }
}
