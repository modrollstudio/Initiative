package studio.modroll.initiative.ui.client;

import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import studio.modroll.initiative.action.BuiltinActions;
import studio.modroll.initiative.client.VanillaHud;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.roll.RollAnimationClientCache;
import studio.modroll.initiative.ui.ActionInvokePayload;
import studio.modroll.initiative.ui.ActionUiClientCache;
import studio.modroll.initiative.ui.ActionUiSnapshot;

public final class ActionUiInput {

    public interface Sender {
        void send(ActionInvokePayload payload);
    }

    private static final double PICK_RANGE = 32.0;

    private static Sender sender = payload -> {};
    private static ResourceLocation pendingAction;
    private static ActionUiSnapshot.TargetKind pendingKind;
    private static List<Integer> pendingTargets = List.of();
    private static Component shownPrompt;

    private ActionUiInput() {}

    public static void setSender(Sender networkSender) {
        sender = networkSender;
    }

    public static void openPanel() {
        if (ActionUiClientCache.current().isPresent()) {
            Minecraft.getInstance().setScreen(new ActionPanelScreen());
        }
    }

    public static void choose(ActionUiSnapshot.Entry entry) {
        if (!entry.isAvailable()) {
            return;
        }
        Minecraft.getInstance().setScreen(null);
        switch (entry.targeting()) {
            case NONE, SELF -> sender.send(ActionInvokePayload.untargeted(entry.id()));
            case ENTITY, POSITION -> {
                pendingAction = entry.id();
                pendingKind = entry.targeting();
                pendingTargets = entry.validTargetIds();
            }
        }
    }

    public static void endTurn() {
        ActionUiClientCache.current()
                .flatMap(snapshot -> snapshot.entry(BuiltinActions.END_TURN))
                .filter(ActionUiSnapshot.Entry::isAvailable)
                .ifPresent(entry -> {
                    cancel();
                    sender.send(ActionInvokePayload.untargeted(entry.id()));
                });
    }

    private static boolean isTargeting() {
        return pendingAction != null;
    }

    public static void cancel() {
        pendingAction = null;
        pendingKind = null;
        pendingTargets = List.of();
        if (shownPrompt != null) {
            if (VanillaHud.overlayMessage()
                    .filter(message -> message == shownPrompt)
                    .isPresent()) {
                VanillaHud.clearOverlayMessage();
            }
            shownPrompt = null;
        }
    }

    public static void tick(Minecraft minecraft) {
        if (!isTargeting()) {
            return;
        }
        if (ActionUiClientCache.current().isEmpty() || minecraft.player == null) {
            cancel();
            return;
        }
        boolean attackPressed = consumePresses(minecraft.options.keyAttack);
        boolean usePressed = consumePresses(minecraft.options.keyUse);
        if (attackPressed) {
            confirm(minecraft);
        } else if (usePressed) {
            cancel();
        }
        if (isTargeting()) {
            showPrompt(minecraft);
        }
    }

    // While the dice tumble, the readout hold would take the prompt in place of the readout.
    private static void showPrompt(Minecraft minecraft) {
        boolean slotTaken = VanillaHud.overlayMessage()
                .filter(message -> message != shownPrompt)
                .isPresent();
        if (slotTaken || RollAnimationClientCache.tumbling(Util.getMillis(), InitiativeConfig.rollAnimation())) {
            return;
        }
        shownPrompt = targetingHint();
        minecraft.gui.setOverlayMessage(shownPrompt, false);
    }

    private static boolean consumePresses(KeyMapping key) {
        boolean pressed = false;
        while (key.consumeClick()) {
            pressed = true;
        }
        return pressed;
    }

    private static Component targetingHint() {
        Minecraft minecraft = Minecraft.getInstance();
        if (pendingKind == ActionUiSnapshot.TargetKind.POSITION) {
            return Component.translatable("initiative.ui.pick_position", ActionBarRenderer.label(pendingAction));
        }
        Optional<Entity> target = pickEntity(minecraft);
        if (target.isEmpty()) {
            return Component.translatable("initiative.ui.pick_target", ActionBarRenderer.label(pendingAction));
        }
        return Component.translatable("initiative.ui.target_ready", target.get().getDisplayName())
                .withStyle(ChatFormatting.GREEN);
    }

    private static void confirm(Minecraft minecraft) {
        Optional<ActionInvokePayload> payload = pendingKind == ActionUiSnapshot.TargetKind.POSITION
                ? atLookedAtBlock(minecraft)
                : atLookedAtEntity(minecraft);
        if (payload.isEmpty()) {
            minecraft.player.displayClientMessage(
                    Component.translatable("initiative.action.invalid_target").withStyle(ChatFormatting.RED), true);
            return;
        }
        sender.send(payload.get());
        cancel();
    }

    private static Optional<ActionInvokePayload> atLookedAtEntity(Minecraft minecraft) {
        return pickEntity(minecraft).map(target -> ActionInvokePayload.on(pendingAction, target.getId()));
    }

    private static Optional<ActionInvokePayload> atLookedAtBlock(Minecraft minecraft) {
        HitResult hit = minecraft.hitResult;
        if (!(hit instanceof BlockHitResult block) || hit.getType() == HitResult.Type.MISS) {
            return Optional.empty();
        }
        return Optional.of(ActionInvokePayload.at(
                pendingAction, Vec3.atCenterOf(block.getBlockPos().above())));
    }

    private static Optional<Entity> pickEntity(Minecraft minecraft) {
        Vec3 eye = minecraft.player.getEyePosition();
        Vec3 end = eye.add(minecraft.player.getViewVector(1.0f).scale(PICK_RANGE));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                minecraft.player,
                eye,
                end,
                new AABB(eye, end).inflate(1.0),
                entity -> pendingTargets.contains(entity.getId()),
                PICK_RANGE * PICK_RANGE);
        return Optional.ofNullable(hit).map(EntityHitResult::getEntity);
    }
}
