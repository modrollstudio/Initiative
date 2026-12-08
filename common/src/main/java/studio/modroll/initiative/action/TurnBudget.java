package studio.modroll.initiative.action;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public final class TurnBudget {

    private double movementRemaining;
    private boolean actionAvailable;
    private boolean bonusActionAvailable;
    private int attacksLeft;
    private Set<ResourceLocation> extraActions = Set.of();
    private boolean extraActionUsed;
    private boolean slowed;
    private int ticks;
    private int nextAttackTick;
    private boolean customTurnFinished;

    public void reset(double movementBudget) {
        reset(movementBudget, Set.of(), false);
    }

    public void reset(double movementBudget, Set<ResourceLocation> extraActions, boolean slowed) {
        movementRemaining = movementBudget;
        actionAvailable = true;
        bonusActionAvailable = true;
        attacksLeft = 0;
        this.extraActions = extraActions;
        extraActionUsed = false;
        this.slowed = slowed;
        ticks = 0;
        nextAttackTick = 0;
        customTurnFinished = false;
    }

    public double movementRemaining() {
        return movementRemaining;
    }

    public void consumeMovement(double distance) {
        movementRemaining = Math.max(0.0, movementRemaining - distance);
    }

    public void addMovement(double distance) {
        movementRemaining += distance;
    }

    public boolean movementExhausted() {
        return movementRemaining <= 0.0;
    }

    public boolean actionAvailable() {
        return actionAvailable;
    }

    public boolean actionAvailableFor(ResourceLocation id) {
        return actionAvailable || extraActionFor(id);
    }

    private boolean extraActionFor(ResourceLocation id) {
        return !extraActionUsed && extraActions.contains(id);
    }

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

    public boolean attackAvailable() {
        return actionAvailable || attacksLeft > 0 || extraActionFor(BuiltinActions.ATTACK);
    }

    public int attacksLeft() {
        return attacksLeft;
    }

    public void useAttack(int attacksPerAction) {
        if (attacksLeft > 0) {
            attacksLeft--;
            return;
        }
        boolean spendsTheExtraAction = !actionAvailable;
        useAction();
        boolean getsFollowUpAttacks = !spendsTheExtraAction && !slowed;
        attacksLeft = getsFollowUpAttacks ? attacksPerAction - 1 : 0;
    }

    int advanceTick() {
        return ticks++;
    }

    boolean attackReadyAt(int tick) {
        return tick >= nextAttackTick;
    }

    void holdAttacksUntil(int tick) {
        nextAttackTick = tick;
    }

    boolean customTurnFinished() {
        return customTurnFinished;
    }

    void finishCustomTurn() {
        customTurnFinished = true;
    }
}
