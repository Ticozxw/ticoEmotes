package com.tico.emotes.client;

import com.tico.emotes.Emote;
import com.tico.emotes.TicoEmotes;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Som preso à posição do jogador. O evento não é registrado, para não barrar clientes sem o mod. */
public class EmoteSound extends MovingSoundInstance {
    private final PlayerEntity player;

    public EmoteSound(PlayerEntity player, Emote emote, float volume) {
        super(SoundEvent.of(new Identifier(TicoEmotes.MOD_ID, emote.id)), SoundCategory.RECORDS,
                SoundInstance.createRandom());
        this.player = player;
        this.volume = volume;
        this.repeat = true;
        this.repeatDelay = 0;
        follow();
    }

    private void follow() {
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }

    /** Encerra o som por dentro, além do SoundManager.stop. */
    public void cancel() {
        this.repeat = false;
        this.volume = 0f;
        setDone();
    }

    @Override
    public void tick() {
        if (player.isRemoved()) setDone();
        else follow();
    }
}
