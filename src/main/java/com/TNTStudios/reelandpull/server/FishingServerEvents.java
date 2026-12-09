package com.TNTStudios.reelandpull.server;

import com.TNTStudios.reelandpull.Config;
import com.TNTStudios.reelandpull.minigame.FishingMinigameSession;
import com.TNTStudios.reelandpull.network.FishingInputPayload;
import com.TNTStudios.reelandpull.network.FishingStatePayload;
import com.TNTStudios.reelandpull.network.OpenFishingMinigamePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FishingServerEvents {
    private static final Map<UUID, ActiveFishing> ACTIVE_BOBBERS = new HashMap<>();

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof FishingHook hook)
                || !(hook.level() instanceof ServerLevel level)
                || !(hook.getPlayerOwner() instanceof ServerPlayer player)
                || hook.isRemoved()) {
            return;
        }

        ActiveFishing active = ACTIVE_BOBBERS.get(hook.getUUID());
        if (active == null) {
            if (hook.isInWater() && hook.getHookedIn() == null) {
                startFishing(hook, player);
            }
            return;
        }

        ItemStack rod = player.getItemInHand(active.hand);
        if (!player.isAlive() || player.level() != level || player.fishing != hook
                || !(rod.getItem() instanceof FishingRodItem)
                || hook.getHookedIn() != null || player.distanceToSqr(hook) > 1024) {
            finish(hook, player, active, FishingStatePayload.LINE_LOST);
            return;
        }

        FishingMinigameSession game = active.game;
        game.tick(active.holding, Config.BAR_GRAVITY.get(), Config.BAR_LIFT.get(),
                Config.BAR_DAMPING.get(), Config.BAR_MAX_VELOCITY.get(), Config.FISH_MAX_SPEED.get(),
                Config.PROGRESS_GAIN_PER_TICK.get(), Config.PROGRESS_LOSS_PER_TICK.get(), hook.getRandom());

        // Water contact starts the minigame. A bouncing bobber can briefly leave the water.
        if (game.isWon()) {
            int count = deliverCatch(level, player, hook, rod, active.hand);
            finish(hook, player, active, count);
        } else if (game.isTimedOut()) {
            finish(hook, player, active, FishingStatePayload.TIMEOUT);
        } else if (game.getTicksElapsed() % FishingStatePayload.UPDATE_INTERVAL == 0) {
            sendState(player, hook.getId(), game, FishingStatePayload.PLAYING);
        }
    }

    private static void startFishing(FishingHook hook, ServerPlayer player) {
        InteractionHand hand = player.getMainHandItem().getItem() instanceof FishingRodItem
                ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (!(player.getItemInHand(hand).getItem() instanceof FishingRodItem)) {
            return;
        }

        float difficulty = 0.85f + hook.getRandom().nextFloat() * 0.65f;
        ACTIVE_BOBBERS.put(hook.getUUID(), new ActiveFishing(
                player.getUUID(), hook.getId(), hand, new FishingMinigameSession(difficulty, hook.getRandom())
        ));
        PacketDistributor.sendToPlayer(player, new OpenFishingMinigamePayload(hook.getId()));
    }

    public static void handleFishingInput(Player sender, FishingInputPayload payload) {
        if (!(sender instanceof ServerPlayer player) || player.fishing == null
                || player.fishing.getId() != payload.bobberEntityId()) {
            return;
        }

        FishingHook hook = player.fishing;
        ActiveFishing active = ACTIVE_BOBBERS.get(hook.getUUID());
        if (active == null || hook.getPlayerOwner() != player || hook.level() != player.level()) {
            return;
        }

        switch (payload.action()) {
            case FishingInputPayload.HOLD -> active.holding = true;
            case FishingInputPayload.RELEASE -> active.holding = false;
            case FishingInputPayload.CANCEL -> {
                ACTIVE_BOBBERS.remove(hook.getUUID());
                hook.discard();
            }
            default -> { }
        }
    }

    @SubscribeEvent
    public static void onHookRemoved(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof FishingHook hook) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ActiveFishing active = ACTIVE_BOBBERS.remove(hook.getUUID());
        if (active == null) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(active.owner);
        if (player != null) {
            sendState(player, active.bobberId, active.game, FishingStatePayload.LINE_LOST);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE_BOBBERS.clear();
    }

    private static void finish(FishingHook hook, ServerPlayer player, ActiveFishing active, int outcome) {
        ACTIVE_BOBBERS.remove(hook.getUUID());
        hook.discard();
        sendState(player, hook.getId(), active.game, outcome);
    }

    private static void sendState(ServerPlayer player, int bobberId, FishingMinigameSession game, int outcome) {
        PacketDistributor.sendToPlayer(player, new FishingStatePayload(bobberId, game.getBarPosition(),
                game.getFishPosition(), game.getProgress(), game.getTicksRemaining(), outcome));
    }

    private static int deliverCatch(ServerLevel level, ServerPlayer player, FishingHook hook,
                                    ItemStack rod, InteractionHand hand) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, hook.position())
                .withParameter(LootContextParams.TOOL, rod)
                .withParameter(LootContextParams.THIS_ENTITY, hook)
                .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                .withLuck(player.getLuck() + EnchantmentHelper.getFishingLuckBonus(level, rod, player))
                .create(LootContextParamSets.FISHING);

        var registries = level.getServer().reloadableRegistries();
        var fishTable = registries.getLootTable(BuiltInLootTables.FISHING_FISH);
        var drops = new ArrayList<>(registries.getLootTable(BuiltInLootTables.FISHING).getRandomItems(params));
        int fishRolls = 1 + hook.getRandom().nextInt(2);
        for (int i = 0; i < fishRolls; i++) {
            drops.addAll(fishTable.getRandomItems(params));
        }

        drops.removeIf(ItemStack::isEmpty);
        if (drops.isEmpty()) {
            drops.add(new ItemStack(Items.COD));
        }

        int count = 0;
        for (ItemStack stack : drops) {
            count += stack.getCount();
            placeCatch(level, player, stack);
        }

        rod.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        level.playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.65f, 1.1f);
        return count;
    }

    private static void placeCatch(ServerLevel level, ServerPlayer player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        while (!stack.isEmpty()) {
            int slot = inventory.getSlotWithRemainingSpace(stack);
            if (slot == -1) {
                slot = inventory.getFreeSlot();
            }
            if (slot == -1) {
                // Inventory.add can consume overflow in creative mode. Drop it at the player's feet.
                ItemEntity overflow = new ItemEntity(level, player.getX(), player.getY() + 0.2, player.getZ(),
                        stack, 0, 0.14, 0);
                overflow.setDefaultPickUpDelay();
                level.addFreshEntity(overflow);
                return;
            }
            int available = Math.min(stack.getMaxStackSize(), inventory.getMaxStackSize()) - inventory.getItem(slot).getCount();
            inventory.add(slot, stack.split(available));
        }
    }

    private static final class ActiveFishing {
        final UUID owner;
        final int bobberId;
        final InteractionHand hand;
        final FishingMinigameSession game;
        boolean holding;

        ActiveFishing(UUID owner, int bobberId, InteractionHand hand, FishingMinigameSession game) {
            this.owner = owner;
            this.bobberId = bobberId;
            this.hand = hand;
            this.game = game;
        }
    }
}
