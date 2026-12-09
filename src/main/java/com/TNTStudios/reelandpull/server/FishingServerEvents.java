package com.TNTStudios.reelandpull.server;

import com.TNTStudios.reelandpull.network.FishingMinigameResultPayload;
import com.TNTStudios.reelandpull.network.OpenFishingMinigamePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class FishingServerEvents {

    // Evita reabrir el minijuego para el mismo anzuelo mientras sigue en el agua
    private static final Set<UUID> ACTIVE_BOBBERS = new HashSet<>();

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof FishingHook hook)) {
            return;
        }
        if (hook.level().isClientSide()) {
            return;
        }

        Player owner = hook.getPlayerOwner();
        if (!(owner instanceof ServerPlayer serverPlayer)) {
            return;
        }

        if (!hook.isAlive() || hook.isRemoved()) {
            ACTIVE_BOBBERS.remove(hook.getUUID());
            return;
        }

        // Inicia el minijuego cuando el anzuelo toca el agua
        if (hook.isInWater() && ACTIVE_BOBBERS.add(hook.getUUID())) {
            float barSize = 0.24f;
            float difficulty = 0.85f + serverPlayer.getRandom().nextFloat() * 0.65f;

            PacketDistributor.sendToPlayer(
                    serverPlayer,
                    new OpenFishingMinigamePayload(hook.getId(), barSize, difficulty)
            );
        }
    }

    public static void handleMinigameResult(Player player, FishingMinigameResultPayload payload) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!(serverPlayer.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Entity entity = serverLevel.getEntity(payload.bobberEntityId());
        if (!(entity instanceof FishingHook hook) || hook.getPlayerOwner() != serverPlayer) {
            return;
        }

        ACTIVE_BOBBERS.remove(hook.getUUID());

        if (payload.success() && hook.isInWater()) {
            ItemStack rodStack = serverPlayer.getMainHandItem().getItem() instanceof FishingRodItem
                    ? serverPlayer.getMainHandItem()
                    : serverPlayer.getOffhandItem();

            LootParams lootParams = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.ORIGIN, hook.position())
                    .withParameter(LootContextParams.TOOL, rodStack)
                    .withParameter(LootContextParams.THIS_ENTITY, hook)
                    .create(LootContextParamSets.FISHING);

            // Tabla base: junk + treasure + pez (vanilla)
            LootTable lootTable = serverLevel.getServer().reloadableRegistries()
                    .getLootTable(BuiltInLootTables.FISHING);

            // Sub-tabla SOLO de peces (cod, salmón, pez globo, pez tropical)
            LootTable fishOnlyTable = serverLevel.getServer().reloadableRegistries()
                    .getLootTable(BuiltInLootTables.FISHING_FISH);

            List<ItemStack> drops = new ArrayList<>(lootTable.getRandomItems(lootParams));

            // Extra: 1-2 tiradas adicionales a la tabla de peces → más variedad
            int extraFishRolls = 1 + serverPlayer.getRandom().nextInt(2); // 1 o 2
            for (int i = 0; i < extraFishRolls; i++) {
                drops.addAll(fishOnlyTable.getRandomItems(lootParams));
            }

            for (ItemStack stack : drops) {
                ItemEntity itemEntity = new ItemEntity(
                        serverLevel,
                        hook.getX(),
                        hook.getY() + 0.2,
                        hook.getZ(),
                        stack
                );
                double dx = serverPlayer.getX() - hook.getX();
                double dy = serverPlayer.getY() - hook.getY();
                double dz = serverPlayer.getZ() - hook.getZ();
                itemEntity.setDeltaMovement(dx * 0.1, dy * 0.1 + Math.sqrt(Math.hypot(dx, dz)) * 0.08, dz * 0.1);
                serverLevel.addFreshEntity(itemEntity);
            }

            serverLevel.playSound(
                    null,
                    serverPlayer.blockPosition(),
                    SoundEvents.FISHING_BOBBER_SPLASH,
                    SoundSource.NEUTRAL,
                    0.8f,
                    1.0f
            );

            if (!rodStack.isEmpty()) {
                rodStack.hurtAndBreak(1, serverPlayer, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            }
        }

        hook.discard();
    }
}