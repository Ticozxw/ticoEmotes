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
    /** Bandeira: se aparece e quanto o mastro inclina (radianos, negativo = para a direita do personagem). */
    public boolean flag;
    public float flagTilt;

    private static float sin(float v) { return (float) Math.sin(v); }
    private static float pos(float v) { return Math.max(0f, v); }

    /** @param ticks tempo desde o início; 10 ticks = 1 batida (120 BPM). */
    public static Pose of(Emote emote, float ticks) {
        Pose p = new Pose();
        switch (emote) {
            case JAMAL -> jamal(p, ticks % emote.loopTicks);
            case BAILAO -> bailao(p, (ticks % emote.loopTicks) / 20f);
            case BANDEIRAO -> bandeirao(p, (ticks % emote.loopTicks) / 20f);
        }
        return p;
    }

    // Passinho do Jamal, a partir do vídeo: um passo a cada 0,375 s, joelhos alternados,
    // antebraços girando na frente e o braço direito subindo cruzado.
    // braço dir. (pitch, giro), braço esq. (pitch, giro), torce, tomba
    private static final float[][] JAMAL = {
        {-2.3f, -0.6f, -0.4f, -0.1f,  0.25f,  0.10f},
        {-1.3f, -0.7f, -0.9f,  0.7f,  0.05f, -0.05f},
        {-0.8f, -0.5f, -1.4f,  0.7f, -0.15f, -0.08f},
        {-1.4f, -0.7f, -0.9f,  0.6f, -0.05f,  0.05f},
        {-2.1f, -0.2f, -0.6f,  0.2f,  0.25f,  0.10f},
        {-1.0f, -0.7f, -1.3f,  0.7f, -0.05f, -0.05f},
        {-2.2f, -0.8f, -1.0f,  0.5f, -0.25f, -0.10f},
        {-1.1f, -0.6f, -0.8f,  0.6f,  0.00f,  0.05f},
    };

    private static void jamal(Pose p, float ticks) {
        float step = ticks / 7.5f;
        int i = (int) step % JAMAL.length;
        float f = Math.min(1f, (step - (int) step) * 1.6f); // chega rápido e segura
        f = f * f * (3 - 2 * f);
        float[] a = JAMAL[(i + JAMAL.length - 1) % JAMAL.length], b = JAMAL[i];
        float[] v = new float[a.length];
        for (int k = 0; k < a.length; k++) v[k] = a[k] + (b[k] - a[k]) * f;

        p.raPitch = v[0];
        p.raYaw = v[1];
        p.laPitch = v[2];
        p.laYaw = v[3];
        p.bodyYaw = v[4];
        p.bodyRoll = v[5];
        p.headRoll = -v[5];
        p.lean = 0.14f;

        float hop = sin((step - (int) step) * PI);
        if (i % 2 == 0) {
            p.rlPitch = -0.85f * hop;
            p.llPitch = 0.12f * hop;
        } else {
            p.llPitch = -0.85f * hop;
            p.rlPitch = 0.12f * hop;
        }
        p.rlRoll = 0.1f;
        p.llRoll = -0.1f;
        p.y = 0.09f * hop;
    }

    // Coreografia copiada de um vídeo, um quadro-chave a cada 0,25 s.
    // tempo, braço dir. (pitch, abre), braço esq. (pitch, abre), perna dir. (pitch, abre),
    // perna esq. (pitch, abre), inclina, torce, tomba, altura, giro
    private static final float[][] BAILAO = {
        {0.0f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.07f, 0.0f, 0.0f},
        {0.25f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.07f, -0.02f, 0.0f},
        {0.5f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, -0.07f, 0.0f, 0.0f},
        {0.75f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, -0.07f, -0.02f, 0.0f},
        {1.0f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.07f, 0.0f, 0.0f},
        {1.25f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.07f, -0.02f, 0.0f},
        {1.5f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, -0.07f, 0.0f, 0.0f},
        {1.75f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, -0.07f, -0.02f, 0.0f},
        {2.0f, -0.1f, 0.15f, -1.2f, -0.8f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f},
        {2.25f, -0.25f, 0.3f, -1.7f, -0.3f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f},
        {2.5f, -0.25f, 0.3f, -1.5f, 0.6f, 0.0f, 0.3f, 0.0f, 0.3f, 0.0f, 0.0f, 0.0f, -0.03f, 0.0f},
        {2.75f, -1.5f, 0.2f, -1.5f, 0.2f, 0.0f, 0.35f, 0.0f, 0.35f, 0.0f, 0.0f, 0.0f, -0.04f, 0.0f},
        {3.0f, -1.7f, 0.4f, -1.7f, 0.4f, 0.0f, 0.3f, 0.0f, 0.3f, 0.0f, 0.0f, 0.1f, -0.03f, 0.0f},
        {3.25f, -0.7f, 0.9f, -0.7f, 0.9f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.0f, -0.07f, 0.0f},
        {3.5f, -0.25f, 0.3f, -2.7f, -0.5f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.0f, -0.15f, -0.01f, 0.0f},
        {3.75f, -0.25f, 0.3f, -2.9f, 0.45f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.15f, -0.07f, 0.0f},
        {4.0f, -0.25f, 0.3f, -2.9f, 0.2f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.0f, -0.07f, 0.0f},
        {4.25f, -0.25f, 0.3f, -2.7f, -0.5f, 0.0f, 0.15f, 0.0f, 0.15f, 0.0f, 0.0f, -0.12f, -0.01f, 0.0f},
        {4.5f, -0.25f, 0.3f, -2.2f, -0.45f, 0.0f, 0.4f, 0.0f, 0.4f, 0.0f, 0.0f, 0.12f, -0.06f, 0.0f},
        {4.75f, -0.25f, 0.3f, -2.2f, -0.45f, 0.0f, 0.3f, 0.0f, 0.3f, 0.0f, 0.0f, 0.0f, -0.03f, 0.0f},
        {5.0f, -0.25f, 0.3f, -1.8f, -0.5f, 0.0f, 0.15f, 0.0f, 0.15f, 0.0f, 0.0f, 0.0f, -0.01f, 0.0f},
        {5.25f, -0.25f, 0.3f, -1.5f, 0.5f, 0.0f, 0.4f, 0.0f, 0.4f, 0.0f, 0.0f, 0.1f, -0.06f, 0.0f},
        {5.5f, -0.25f, 0.3f, -1.3f, 0.2f, 0.0f, 0.35f, 0.0f, 0.35f, 0.0f, 0.0f, 0.0f, -0.04f, 0.0f},
        {5.75f, -0.9f, -0.5f, -0.9f, -0.5f, 0.0f, 0.2f, 0.0f, 0.2f, 0.15f, 0.0f, 0.0f, -0.01f, 0.0f},
        {6.0f, -0.7f, 0.9f, -0.7f, 0.9f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.0f, -0.07f, 0.0f},
        {6.25f, -0.25f, 0.3f, -2.5f, 0.1f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.0f, 0.0f, -0.01f, 0.0f},
        {6.5f, -0.25f, 0.3f, -2.7f, 0.6f, 0.0f, 0.4f, 0.0f, 0.4f, 0.0f, 0.0f, 0.15f, -0.06f, 0.0f},
        {6.75f, -0.25f, 0.3f, -2.3f, 1.0f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.2f, -0.07f, 0.0f},
        {7.0f, -0.25f, 0.3f, -2.7f, -0.5f, 0.0f, 0.15f, 0.0f, 0.15f, 0.0f, 0.0f, -0.12f, -0.01f, 0.0f},
        {7.25f, -0.25f, 0.3f, -2.5f, 0.1f, 0.0f, 0.3f, 0.0f, 0.3f, 0.0f, 0.0f, 0.0f, -0.03f, 0.0f},
        {7.5f, -0.25f, 0.3f, -1.3f, -0.6f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.0f, 0.0f, -0.01f, 0.0f},
        {7.75f, -0.5f, 0.9f, -0.5f, 0.9f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.0f, -0.07f, 0.0f},
        {8.0f, -1.9f, 0.4f, -1.9f, 0.4f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.0f, -0.1f, -0.01f, 0.0f},
        {8.25f, -2.3f, 0.4f, -2.6f, 0.4f, 0.0f, 0.25f, 0.0f, 0.25f, 0.0f, 0.0f, 0.0f, -0.02f, 0.0f},
        {8.5f, -0.25f, 0.3f, -2.8f, 0.2f, 0.0f, 0.35f, 0.0f, 0.35f, 0.0f, 0.0f, 0.1f, -0.04f, 0.0f},
        {8.75f, -0.25f, 0.3f, -2.4f, 0.9f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.18f, -0.07f, 0.0f},
        {9.0f, -0.25f, 0.3f, -2.9f, 0.2f, 0.0f, 0.25f, 0.0f, 0.25f, 0.0f, 0.0f, 0.0f, -0.02f, 0.0f},
        {9.25f, -0.25f, 0.3f, -2.9f, 0.2f, 0.0f, 0.12f, 0.9f, 0.1f, 0.0f, 0.0f, 0.0f, 0.0f, 90.0f},
        {9.5f, -0.25f, 0.3f, -2.2f, -0.45f, 0.9f, 0.1f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 200.0f},
        {9.75f, -0.25f, 0.3f, -1.8f, 0.0f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 360.0f},
        {10.0f, -0.25f, 0.3f, -0.25f, 0.3f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 360.0f},
        {10.25f, 0.5f, 0.2f, 0.5f, 0.2f, 0.0f, 0.12f, 0.0f, 0.12f, 0.2f, 0.0f, 0.0f, 0.0f, 360.0f},
        {10.5f, 0.3f, 0.2f, 0.3f, 0.2f, 0.0f, 0.12f, 0.0f, 0.12f, 0.25f, 0.0f, 0.0f, 0.0f, 360.0f},
        {10.75f, -0.5f, 0.5f, -0.5f, 0.5f, 0.0f, 0.8f, 0.0f, 0.8f, 0.0f, 0.0f, 0.0f, -0.21f, 360.0f},
        {11.0f, -0.7f, 1.0f, -0.7f, 1.0f, 0.0f, 1.2f, 0.0f, 1.2f, 0.0f, 0.0f, 0.0f, -0.45f, 360.0f},
        {11.25f, -2.7f, 0.7f, -2.7f, 0.7f, 0.0f, 1.1f, 0.0f, 1.1f, 0.0f, 0.0f, 0.0f, -0.38f, 360.0f},
        {11.5f, -3.0f, -0.35f, -3.0f, -0.35f, 0.0f, 1.05f, 0.0f, 1.05f, 0.0f, 0.0f, 0.0f, -0.35f, 360.0f},
        {11.75f, -3.0f, -0.35f, -3.0f, -0.35f, 0.0f, 1.2f, 0.0f, 1.2f, 0.0f, 0.0f, 0.08f, -0.45f, 360.0f},
        {12.0f, -3.0f, -0.35f, -3.0f, -0.35f, 0.0f, 1.05f, 0.0f, 1.05f, 0.0f, 0.0f, -0.08f, -0.35f, 360.0f},
        {12.25f, -3.0f, -0.35f, -3.0f, -0.35f, 0.0f, 1.2f, 0.0f, 1.2f, 0.0f, 0.0f, 0.0f, -0.45f, 360.0f},
        {12.5f, -2.7f, 0.6f, -2.7f, 0.6f, 0.0f, 0.85f, 0.0f, 0.85f, 0.0f, 0.0f, 0.0f, -0.24f, 360.0f},
        {12.75f, -0.8f, 0.3f, -0.8f, 0.3f, 0.0f, 0.4f, 0.0f, 0.4f, 0.7f, 0.0f, 0.0f, -0.06f, 360.0f},
        {13.0f, -0.6f, 0.2f, -0.6f, 0.2f, 0.0f, 0.5f, 0.0f, 0.5f, 0.95f, 0.0f, 0.0f, -0.09f, 360.0f},
        {13.25f, -0.4f, 0.3f, -1.3f, 0.2f, 0.0f, 0.35f, 0.0f, 0.35f, 0.35f, 0.0f, 0.0f, -0.04f, 360.0f},
        {13.5f, -0.25f, 0.3f, -1.9f, -0.4f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 360.0f},
        {13.75f, -0.25f, 0.3f, -1.3f, -0.6f, 0.0f, 0.12f, -1.4f, 0.1f, 0.0f, 0.0f, 0.0f, 0.0f, 360.0f},
        {14.0f, -0.25f, 0.3f, -1.9f, -0.3f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.3f, 0.0f, 0.0f, 360.0f},
        {14.25f, -1.3f, -0.6f, -1.3f, -0.6f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.4f, 0.0f, 0.0f, 360.0f},
        {14.5f, -1.3f, -0.6f, -1.3f, -0.6f, -1.4f, 0.1f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 360.0f},
        {14.75f, -1.8f, -0.6f, -1.8f, -0.6f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, -0.3f, 0.0f, 0.0f, 360.0f},
        {15.0f, -0.6f, 0.2f, -0.6f, 0.2f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, -0.2f, 0.0f, 0.0f, 360.0f},
        {15.25f, -0.25f, 0.3f, -2.4f, 0.3f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.4f, 0.0f, -0.01f, 360.0f},
        {15.5f, -0.7f, -0.3f, -0.7f, -0.3f, 0.0f, 0.35f, 0.0f, 0.35f, 0.3f, 0.3f, 0.0f, -0.04f, 360.0f},
        {15.75f, -1.0f, 0.3f, -1.0f, 0.3f, 0.0f, 0.45f, 0.0f, 0.45f, 0.25f, -0.3f, 0.0f, -0.07f, 360.0f},
        {16.0f, -0.8f, 0.6f, -0.8f, 0.6f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.0f, 0.0f, -0.01f, 360.0f},
        {16.25f, -0.2f, 1.6f, -0.2f, 2.2f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.0f, -0.07f, 360.0f},
        {16.5f, -1.8f, -0.5f, -1.8f, -0.5f, 0.0f, 0.15f, 0.0f, 0.15f, 0.0f, 0.0f, 0.0f, -0.01f, 360.0f},
        {16.75f, -1.5f, -0.4f, -2.7f, 0.2f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.0f, 0.0f, -0.01f, 360.0f},
        {17.0f, -0.25f, 0.3f, -2.7f, -0.3f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.0f, -0.12f, -0.01f, 360.0f},
        {17.25f, -0.25f, 0.3f, -2.2f, 1.0f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.15f, -0.07f, 360.0f},
        {17.5f, -0.25f, 0.3f, -2.9f, 0.2f, 0.0f, 0.35f, 0.0f, 0.35f, 0.0f, 0.0f, 0.0f, -0.04f, 360.0f},
        {17.75f, -0.25f, 0.3f, -2.9f, 0.2f, 0.0f, 0.12f, 0.9f, 0.1f, 0.0f, 0.0f, 0.0f, 0.0f, 450.0f},
        {18.0f, -0.25f, 0.3f, -2.2f, -0.45f, 0.9f, 0.1f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 560.0f},
        {18.5f, -0.6f, 0.2f, -1.2f, 0.0f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 690.0f},
        {18.75f, -0.1f, 0.15f, -1.3f, -0.6f, 0.0f, 0.12f, -1.4f, 0.1f, 0.0f, 0.0f, 0.0f, 0.0f, 720.0f},
        {19.0f, -0.25f, 0.3f, -2.0f, 0.1f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 720.0f},
        {19.25f, -0.25f, 0.3f, -1.3f, -0.6f, 0.0f, 0.12f, -1.4f, 0.1f, 0.0f, 0.0f, 0.0f, 0.0f, 720.0f},
        {19.5f, -0.25f, 0.3f, -2.2f, -0.45f, 0.0f, 0.12f, -1.0f, 0.3f, 0.0f, 0.0f, 0.0f, 0.0f, 720.0f},
        {19.75f, -0.25f, 0.3f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 720.0f},
        {20.0f, -0.25f, 0.3f, -1.3f, -0.6f, -1.4f, 0.1f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 720.0f},
        {20.25f, -1.8f, -0.5f, -1.8f, -0.5f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 720.0f},
        {20.5f, -1.0f, -0.4f, -1.0f, -0.4f, 0.0f, 0.15f, 0.0f, 0.15f, 0.0f, 0.4f, 0.0f, -0.01f, 720.0f},
        {20.75f, -1.0f, 0.0f, -1.6f, 0.6f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.5f, 0.0f, -0.01f, 720.0f},
        {21.0f, -1.1f, -0.4f, -1.1f, -0.4f, 0.0f, 0.45f, 0.0f, 0.45f, 0.25f, 0.4f, 0.0f, -0.07f, 720.0f},
        {21.25f, -1.1f, -0.4f, -1.1f, -0.4f, 0.0f, 0.6f, 0.0f, 0.6f, 0.3f, 0.2f, 0.0f, -0.12f, 720.0f},
        {21.5f, -0.5f, 0.2f, -0.5f, 0.2f, 0.0f, 0.55f, 0.0f, 0.55f, 0.2f, 0.0f, 0.0f, -0.1f, 720.0f},
        {21.75f, -0.2f, 1.75f, -0.2f, 2.1f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.0f, -0.07f, 720.0f},
        {22.0f, -2.8f, 0.5f, -2.8f, 0.5f, 0.0f, 0.25f, 0.0f, 0.25f, 0.0f, 0.0f, 0.0f, -0.02f, 720.0f},
        {22.25f, -1.7f, -0.6f, -1.7f, -0.6f, 0.0f, 0.2f, 0.0f, 0.2f, 0.0f, 0.0f, -0.12f, -0.01f, 720.0f},
        {22.5f, -1.3f, -0.6f, -2.6f, 0.3f, 0.0f, 0.25f, 0.0f, 0.25f, 0.0f, 0.0f, 0.0f, -0.02f, 720.0f},
        {22.75f, -0.25f, 0.3f, -2.6f, 0.4f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.1f, -0.07f, 720.0f},
        {23.0f, -0.25f, 0.3f, -2.2f, 1.0f, 0.0f, 0.5f, 0.0f, 0.5f, 0.0f, 0.0f, 0.18f, -0.09f, 720.0f},
        {23.25f, -1.3f, -0.6f, -2.9f, 0.2f, 0.0f, 0.3f, 0.0f, 0.3f, 0.0f, 0.0f, 0.0f, -0.03f, 720.0f},
        {23.5f, -3.0f, -0.35f, -3.0f, -0.35f, 0.0f, 0.3f, 0.0f, 0.3f, 0.0f, 0.0f, -0.1f, -0.03f, 720.0f},
        {23.75f, -3.0f, -0.35f, -3.0f, -0.35f, 0.0f, 0.45f, 0.0f, 0.45f, 0.0f, 0.0f, 0.12f, -0.07f, 720.0f},
        {24.35f, -0.1f, 0.15f, -2.2f, -0.45f, 0.0f, 0.12f, 0.0f, 0.12f, 0.0f, 0.0f, 0.0f, 0.0f, 720.0f}
    };

    private static void bailao(Pose p, float seconds) {
        int i = 0;
        while (i < BAILAO.length - 2 && BAILAO[i + 1][0] <= seconds) i++;
        float[] a = BAILAO[i], b = BAILAO[i + 1];
        float f = Math.max(0f, Math.min(1f, (seconds - a[0]) / (b[0] - a[0])));
        f = f * f * (3 - 2 * f);
        float[] v = new float[a.length];
        for (int k = 1; k < a.length; k++) v[k] = a[k] + (b[k] - a[k]) * f;

        p.raPitch = v[1];
        p.raRoll = v[2];
        p.laPitch = v[3];
        p.laRoll = -v[4];
        // Braço cruzando o corpo: gira para dentro.
        p.raYaw = Math.min(0f, v[2]);
        p.laYaw = -Math.min(0f, v[4]);
        p.rlPitch = v[5];
        p.rlRoll = v[6];
        p.llPitch = v[7];
        p.llRoll = -v[8];
        p.lean = v[9];
        p.bodyYaw = v[10];
        p.bodyRoll = v[11];
        p.headRoll = -v[11] * 0.6f;
        p.y = v[12];
        p.spin = v[13];
    }

    private static float smooth(float from, float to, float t) {
        float f = Math.max(0f, Math.min(1f, (t - from) / (to - from)));
        return f * f * (3 - 2 * f);
    }

    // 5 s: segura o mastro, joga a bandeira para o lado (1,2 a 1,9 s) e traz de volta (2,3 a 3 s).
    private static void bandeirao(Pose p, float t) {
        float k = smooth(1.2f, 1.9f, t) - smooth(2.3f, 3.0f, t);
        p.flag = true;
        p.flagTilt = -0.55f * k;
        p.laRoll = -(1.5f + 1.2f * k);
        p.raRoll = 0.45f + 0.65f * k;
        p.rlRoll = 0.18f + 0.15f * k;
        p.llRoll = -0.18f - 0.15f * k;
        p.bodyRoll = -0.1f * k;
        p.headRoll = 0.08f * k;
    }
}
