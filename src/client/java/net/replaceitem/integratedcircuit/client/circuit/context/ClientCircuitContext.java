package net.replaceitem.integratedcircuit.client.circuit.context;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.replaceitem.integratedcircuit.circuit.context.CircuitContext;
import org.jspecify.annotations.Nullable;

public interface ClientCircuitContext extends CircuitContext {
    BlockPos getBlockPos();
    LocalPlayer getPlayer();
    void playSound(@Nullable Player except, SoundEvent sound, SoundSource category, float volume, float pitch);
}
