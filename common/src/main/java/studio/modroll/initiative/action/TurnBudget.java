package studio.modroll.initiative.action;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * One participant's per-turn resources: a movement budget, one action, one bonus action and the
 * attacks its Attack action opened, reset at the start of each turn, with how far into the turn it
 * is driven. Another mod can add an extra action for some actions only, or slow the turn: an action or
 * a bonus action, not both, and one attack. Only those acting on the current turn ever have one, which is why the reaction — spent
 * off-turn — lives per-participant on {@link EncounterFlags} instead.
 */
public final class TurnBudget {

    private double movementRemaining;
    private boolean actionAvailable;
    private boolean bonusActionAvailable;
    private int attacksLeft;
    private Set<ResourceLocation> extraAction = Set.of();
    private boolean extraActionUsed;
    private boolean slowed;
    private int ticks;
    private int nextAttackTick;
    private boolean done;

    public void reset(double movementBudget) {
        reset(movementBudget, Set.of(), false);
    }

    public void reset(double movementBudget, Set<ResourceLocation> extraAction, boolean slowed) {
        movementRemaining = movementBudget;
        actionAvailable = true;
        bonusActionAvailable = true;
        attacksLeft = 0;
        this.extraAction = extraAction;
        extraActionUsed = false;
        this.slowed = slowed;
        ticks = 0;
        nextAttackTick = 0;
        done = false;
    }

    public double movementRemaining() {
        return movementRemaining;
    }

    public void consumeMovement(double distance) {
        movementRemaining = Math.max(0.0, movementRemaining - distance);
    }

    /** Dash: grants extra movement this turn on top of whatever is left. */
    public void addMovement(double distance) {
        movementRemaining += distance;
    }

    public boolean movementExhausted() {
        return movementRemaining <= 0.0;
    }

    public boolean actionAvailable() {
        return actionAvailable;
    }

    /** Whether action {@code id} can be taken: with the action, or with an extra action that allows it. */
    public boolean actionAvailable(ResourceLocation id) {
        return actionAvailable || extraActionFor(id);
    }

    private boolean extraActionFor(ResourceLocation id) {
        return !extraActionUsed && extraAction.contains(id);
    }

    /** The action, or once it is spent the extra action. */
    public void useAction() {
        if (!actionAvailable) {
            extraActionUsed = true;
            return;
        }
        actionAvailable = false;
        if (slowed) {
            bonusActionAvailable = false;
        }
    }

    public boolean bonusActionAvailable() {
        return bonusActionAvailable;
    }

    public void useBonusAction() {
        bonusActionAvailable = false;
        if (slowed) {
            actionAvailable = false;
        }
    }

    /** Whether the Attack action has an attack left: the action itself, one it opened, or an extra action's one. */
    public boolean attackAvailable() {
        return actionAvailable || attacksLeft > 0 || extraActionFor(BuiltinActions.ATTACK);
    }

    public int attacksLeft() {
        return attacksLeft;
    }

    /**
     * One of the opened attacks, or else the action, which opens the rest of its {@code attacksPerAction}, one in all
     * when slowed, or else the extra action's one attack.
     */
    public void useAttack(int attacksPerAction) {
        if (attacksLeft > 0) {
            attacksLeft--;
            return;
        }
        boolean extra = !actionAvailable;
        useAction();
        attacksLeft = extra || slowed ? 0 : attacksPerAction - 1;
    }

    /** How far into the turn this tick is, 0 on its first; each call is the next tick. */
    int nextTick() {
        return ticks++;
    }

    boolean attackReadyAt(int tick) {
        return tick >= nextAttackTick;
    }

    void holdAttacksUntil(int tick) {
        nextAttackTick = tick;
    }

    /** A turn handler said its mob is done; the shared turn may still be waiting on the other half. */
    boolean done() {
        return done;
    }

    void finish() {
        done = true;
    }
}
