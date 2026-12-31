package com.tico.emotes.client;

import com.tico.emotes.Emote;

/** Ângulos em radianos. Braço/perna: pitch negativo = para a frente; roll: direito + e esquerdo - abrem. */
public final class Pose {
    private static final float PI = (float) Math.PI;

    public float headPitch, headYaw, headRoll;
    public float lean, bodyYaw, bodyRoll;
    public float raPitch, raYaw, raRoll = 0.08f;
    public float laPitch, laYaw, laRoll = -0.08f;
    public float rlPitch, rlRoll;
    public float llPitch, llRoll;
    /** Corpo inteiro: deslocamento em blocos e giro em graus. */
    public float x, y, spin;

    private static float sin(float v) { return (float) Math.sin(v); }
    private static float pos(float v) { return Math.max(0f, v); }

    /** @param ticks tempo desde o início; 10 ticks = 1 batida (120 BPM). */
    public static Pose of(Emote emote, float ticks) {
        float b = (ticks % Emote.LOOP_TICKS) / 10f;
        Pose p = new Pose();
        switch (emote) {
            case JAMAL -> jamal(p, b);
            case BAILAO -> bailao(p, b);
            case DEFAULT_DANCE -> defaultDance(p, b);
            case ORANGE_JUSTICE -> orange(p, b);
        }
        return p;
    }

    // Passinho rápido: pernas cruzando, braços em soco alternado.
    private static void jamal(Pose p, float b) {
        float s = sin(b * 2 * PI);
        float h = sin(b * PI);
        p.rlRoll = 0.35f * s;
        p.llRoll = 0.35f * s;
        p.rlPitch = -0.6f * pos(h);
        p.llPitch = -0.6f * pos(-h);
        p.raPitch = -1.4f + 0.6f * s;
        p.laPitch = -1.4f - 0.6f * s;
        p.raYaw = -0.35f;
        p.laYaw = 0.35f;
        p.bodyYaw = 0.3f * h;
        p.headRoll = 0.2f * s;
        p.x = 0.12f * h;
        p.y = 0.08f * Math.abs(s);
    }

    // Duas batidas na coxa e depois braços para cima, rodando o quadril.
    private static void bailao(Pose p, float b) {
        float s = sin(b * PI);
        float beat = Math.abs(sin(b * PI));
        if (b % 4 < 2) {
            float clap = Math.abs(sin(b * 2 * PI));
            p.raPitch = -0.25f - 0.5f * clap;
            p.laPitch = -0.25f - 0.5f * clap;
            p.raRoll = 0.05f + 0.35f * clap;
            p.laRoll = -p.raRoll;
            p.lean = 0.3f;
        } else {
            p.raPitch = -2.6f + 0.3f * s;
            p.laPitch = -2.6f - 0.3f * s;
            p.raRoll = 0.35f + 0.25f * s;
            p.laRoll = -0.35f + 0.25f * s;
        }
        p.rlPitch = -0.45f * pos(s);
        p.llPitch = -0.45f * pos(-s);
        p.rlRoll = 0.1f;
        p.llRoll = -0.1f;
        p.bodyRoll = 0.12f * s;
        p.headRoll = -0.15f * s;
        p.x = 0.15f * sin(b * PI / 2);
        p.y = 0.06f * beat;
    }

    // Quatro trechos de 2 batidas: braços cruzados, chutes, laço no alto e giro.
    private static void defaultDance(Pose p, float b) {
        float s = sin(b * 2 * PI);
        int part = (int) (b / 2) % 4;
        switch (part) {
            case 0 -> {
                p.raPitch = -1.5f + 0.35f * s;
                p.laPitch = -1.5f - 0.35f * s;
                p.raYaw = -0.7f;
                p.laYaw = 0.7f;
                p.bodyYaw = 0.25f * s;
                p.y = 0.08f * Math.abs(s);
            }
            case 1 -> {
                p.rlPitch = -1.1f * pos(s);
                p.llPitch = -1.1f * pos(-s);
                p.raPitch = 0.9f * s;
                p.laPitch = -0.9f * s;
                p.raRoll = 0.5f;
                p.laRoll = -0.5f;
                p.y = 0.12f * Math.abs(s);
            }
            case 2 -> {
                p.raPitch = -2.8f + 0.4f * sin(b * 4 * PI);
                p.raRoll = 0.4f * (float) Math.cos(b * 4 * PI);
                p.laRoll = -0.9f;
                p.laYaw = 0.4f;
                p.rlRoll = 0.3f * pos(s);
                p.llRoll = -0.3f * pos(-s);
                p.bodyRoll = 0.15f * s;
                p.headYaw = 0.3f * s;
            }
            default -> {
                p.spin = 360f * ((b % 2) / 2f);
                p.raRoll = 1.5f;
                p.laRoll = -1.5f;
                p.rlRoll = 0.2f;
                p.llRoll = -0.2f;
                p.y = 0.15f * Math.abs(sin(b * PI / 2));
            }
        }
    }

    // Braços balançam juntos de um lado ao outro, alternando frente/trás; joelhos para dentro e fora.
    private static void orange(Pose p, float b) {
        float s = sin(b * 2 * PI);
        float c = (float) Math.cos(b * PI);
        p.raRoll = 0.15f + 0.9f * s;
        p.laRoll = -0.15f + 0.9f * s;
        p.raPitch = c > 0 ? -0.7f : 0.7f;
        p.laPitch = p.raPitch;
        p.rlRoll = 0.25f * s;
        p.llRoll = -0.25f * s;
        p.bodyRoll = -0.18f * s;
        p.lean = 0.15f;
        p.headRoll = 0.25f * s;
        p.headPitch = 0.15f * c;
        p.x = -0.08f * s;
        p.y = 0.07f * Math.abs(s);
    }
}
