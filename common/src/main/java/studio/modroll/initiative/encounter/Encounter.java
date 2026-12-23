package studio.modroll.initiative.encounter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import studio.modroll.initiative.action.EncounterFlags;
import studio.modroll.initiative.action.RangedShot;
import studio.modroll.initiative.action.TurnBudget;
import studio.modroll.initiative.action.TurnRules;
import studio.modroll.initiative.hud.TurnOrderSnapshot;
import studio.modroll.initiative.turn.TurnOrder;
import studio.modroll.initiative.ui.ActionUiSnapshot;

public final class Encounter {

    public enum Side {
        PLAYER,
        HOSTILE
    }

    private final UUID id = UUID.randomUUID();
    private final Vec3 center;
    private final Map<UUID, Side> participants = new LinkedHashMap<>();
    private final Map<UUID, Long> joinedAtGameTime = new LinkedHashMap<>();
    private final Set<UUID> allies = new LinkedHashSet<>();
    private final Set<UUID> aggressors = new LinkedHashSet<>();
    private final Set<UUID> openingAttacks = new LinkedHashSet<>();
    private final Map<UUID, RangedShot> shots = new HashMap<>();
    private final TurnOrder turnOrder = new TurnOrder();
    private final Map<UUID, TurnBudget> budgets = new HashMap<>();
    private final EncounterFlags flags = new EncounterFlags();
    private final List<BooleanSupplier> holds = new ArrayList<>();
    private Optional<UUID> startedTurn = Optional.empty();
    private int startedRound = -1;
    private final Map<UUID, ActionUiSnapshot> lastActionUiSnapshots = new LinkedHashMap<>();
    private TurnOrderSnapshot lastHudSnapshot;
    private int budgetRound = -1;
    private UUID budgetTurn;
    private Vec3 movementAnchor;
    private boolean teleported;

    public Encounter(Vec3 center) {
        this.center = center;
    }

    public UUID id() {
        return id;
    }

    public Vec3 center() {
        return center;
    }

    public TurnOrderSnapshot lastHudSnapshot() {
        return lastHudSnapshot;
    }

    public void setLastHudSnapshot(TurnOrderSnapshot snapshot) {
        lastHudSnapshot = snapshot;
    }

    public ActionUiSnapshot lastActionUiSnapshot(UUID participant) {
        return lastActionUiSnapshots.get(participant);
    }

    public void setLastActionUiSnapshot(UUID participant, ActionUiSnapshot snapshot) {
        lastActionUiSnapshots.put(participant, snapshot);
    }

    public TurnOrder turnOrder() {
        return turnOrder;
    }

    public void add(UUID participant, Side side, long gameTime) {
        participants.put(participant, side);
        joinedAtGameTime.put(participant, gameTime);
    }

    public void remove(UUID participant) {
        participants.remove(participant);
        joinedAtGameTime.remove(participant);
        allies.remove(participant);
        aggressors.remove(participant);
        openingAttacks.remove(participant);
        shots.values().removeIf(shot -> shot.shooter().equals(participant));
        lastActionUiSnapshots.remove(participant);
        turnOrder.remove(participant);
        flags.remove(participant);
    }

    /** Adds a mob that fights for {@code owner} and acts right after them. */
    public void addAlly(UUID ally, UUID owner, long gameTime) {
        add(ally, side(owner), gameTime);
        allies.add(ally);
    }

    public boolean isAlly(UUID participant) {
        return allies.contains(participant);
    }

    public boolean isHostile(UUID participant) {
        return side(participant) == Side.HOSTILE;
    }

    public void markAggressor(UUID participant) {
        aggressors.add(participant);
    }

    public boolean isAggressor(UUID participant) {
        return aggressors.contains(participant);
    }

    public void markOpeningAttack(UUID participant) {
        openingAttacks.add(participant);
    }

    public boolean consumeOpeningAttack(UUID participant) {
        return openingAttacks.remove(participant);
    }

    public void forgetOpeningAttacks() {
        openingAttacks.clear();
    }

    public void recordShot(UUID projectile, RangedShot shot) {
        shots.put(projectile, shot);
    }

    public Optional<RangedShot> shotOf(UUID projectile) {
        return Optional.ofNullable(shots.get(projectile));
    }

    public Optional<RangedShot> shotLoosedOnTick(UUID shooter, long gameTime) {
        return shots.values().stream()
                .filter(shot -> shot.shooter().equals(shooter) && shot.firedAt() == gameTime)
                .findFirst();
    }

    public void forgetShots(Predicate<UUID> projectileGone) {
        shots.keySet().removeIf(projectileGone);
    }

    public boolean joinedBefore(UUID participant, long gameTime) {
        Long joined = joinedAtGameTime.get(participant);
        return joined != null && joined < gameTime;
    }

    public boolean contains(UUID participant) {
        return participants.containsKey(participant);
    }

    public Side side(UUID participant) {
        return participants.get(participant);
    }

    public TurnBudget budgetFor(UUID actor, double movementBudget) {
        return budgetFor(actor, budget -> budget.reset(movementBudget));
    }

    public TurnBudget budgetFor(LivingEntity actor, double movementBudget) {
        return budgetFor(
                actor.getUUID(),
                budget -> budget.reset(movementBudget, TurnRules.extraAction(actor), TurnRules.slowed(actor)));
    }

    private TurnBudget budgetFor(UUID actor, Consumer<TurnBudget> reset) {
        int round = turnOrder.round();
        UUID turn = turnOrder.currentTurn().orElse(null);
        if (round != budgetRound || !Objects.equals(turn, budgetTurn)) {
            budgetRound = round;
            budgetTurn = turn;
            budgets.clear();
            movementAnchor = null;
            teleported = false;
        }
        return budgets.computeIfAbsent(actor, participant -> {
            TurnBudget budget = new TurnBudget();
            reset.accept(budget);
            flags.beginTurn(participant);
            return budget;
        });
    }

    public TurnBudget budget() {
        return budgets.getOrDefault(budgetTurn, new TurnBudget());
    }

    public EncounterFlags flags() {
        return flags;
    }

    public Optional<UUID> startedTurn() {
        return startedTurn;
    }

    public int startedRound() {
        return startedRound;
    }

    public void startTurn(Optional<UUID> participant, int round) {
        startedTurn = participant;
        startedRound = round;
    }

    public void clearStartedTurn() {
        startedTurn = Optional.empty();
    }

    public void holdTurnsUntil(BooleanSupplier released) {
        holds.add(released);
    }

    public boolean held() {
        holds.removeIf(BooleanSupplier::getAsBoolean);
        return !holds.isEmpty();
    }

    public Vec3 movementAnchor() {
        return movementAnchor;
    }

    public void setMovementAnchor(Vec3 anchor) {
        movementAnchor = anchor;
    }

    public void noteTeleport() {
        teleported = true;
    }

    public boolean consumeTeleport() {
        boolean noted = teleported;
        teleported = false;
        return noted;
    }

    public Set<UUID> participants() {
        return Set.copyOf(participants.keySet());
    }

    public boolean isOver() {
        boolean playerLeft =
                participants.keySet().stream().anyMatch(participant -> !isHostile(participant) && !isAlly(participant));
        return !playerLeft || !participants.containsValue(Side.HOSTILE);
    }

    public boolean isWithin(Vec3 pos, double radius) {
        return center.distanceToSqr(pos) <= radius * radius;
    }
}
