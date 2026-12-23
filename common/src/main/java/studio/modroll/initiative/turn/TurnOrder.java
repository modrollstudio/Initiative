package studio.modroll.initiative.turn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class TurnOrder {

    private static final int TICKS_PER_SECOND = 20;

    private final List<InitiativeEntry> entries = new ArrayList<>();
    private final Set<UUID> actedThisRound = new HashSet<>();
    private final List<UUID> skippedTurns = new ArrayList<>();
    private final Map<UUID, UUID> riders = new HashMap<>();
    private final Set<UUID> allies = new HashSet<>();
    private final Set<UUID> passedOverThisRound = new HashSet<>();
    private int currentIndex = 0;
    private int round = 1;
    private int ticksInCurrentTurn = 0;
    private boolean started = false;

    public void insert(InitiativeEntry entry) {
        int position = insertionPoint(entry);
        entries.add(position, entry);
        if (started && position <= currentIndex) {
            currentIndex++;
        }
    }

    /** Gives {@code ally} the turn after {@code owner}'s and those of the allies the owner has already. */
    public void insertAfter(UUID ally, UUID owner) {
        int position = indexOf(owner);
        if (position < 0) {
            return;
        }
        InitiativeEntry ownerEntry = entries.get(position);
        do {
            position++;
        } while (position < entries.size()
                && allies.contains(entries.get(position).participant()));
        entries.add(position, new InitiativeEntry(ally, ownerEntry.total(), ownerEntry.bonus()));
        allies.add(ally);
        if (started && position <= currentIndex) {
            currentIndex++;
        }
    }

    public void insertHavingActed(InitiativeEntry entry) {
        insert(entry);
        boolean slotStillAheadThisRound = !started || indexOf(entry.participant()) > currentIndex;
        if (slotStillAheadThisRound) {
            actedThisRound.add(entry.participant());
            skipTurnsAlreadyTaken();
        }
    }

    public void follow(UUID mount, UUID rider) {
        int from = indexOf(mount);
        int riderIndex = indexOf(rider);
        if (rider.equals(riders.get(mount)) || from < 0 || riderIndex < 0) {
            return;
        }
        UUID current = currentTurn().orElseThrow();
        InitiativeEntry riderEntry = entries.get(riderIndex);
        entries.remove(from);
        entries.add(indexOf(rider) + 1, new InitiativeEntry(mount, riderEntry.total(), riderEntry.bonus()));
        riders.put(mount, rider);
        passedOverThisRound.remove(mount);
        if (!current.equals(mount)) {
            currentIndex = indexOf(current);
            return;
        }
        currentIndex = from;
        ticksInCurrentTurn = 0;
        if (currentIndex >= entries.size()) {
            currentIndex = 0;
            startNextRound();
        }
        skipTurnsAlreadyTaken();
    }

    public void stopFollowing(UUID mount) {
        if (riders.remove(mount) != null) {
            passedOverThisRound.add(mount);
        }
    }

    public boolean isActing(UUID participant) {
        UUID current = currentTurn().orElse(null);
        return current != null && (current.equals(participant) || current.equals(riders.get(participant)));
    }

    public Optional<UUID> mountOf(UUID rider) {
        return riders.entrySet().stream()
                .filter(pair -> pair.getValue().equals(rider))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public void remove(UUID participant) {
        int index = indexOf(participant);
        if (index < 0) {
            return;
        }
        riders.remove(participant);
        allies.remove(participant);
        passedOverThisRound.remove(participant);
        mountOf(participant).ifPresent(this::stopFollowing);
        entries.remove(index);
        actedThisRound.remove(participant);
        if (index < currentIndex) {
            currentIndex--;
            return;
        }
        if (index == currentIndex) {
            ticksInCurrentTurn = 0;
            wrapPastTheLastTurn();
            skipTurnsAlreadyTaken();
        }
    }

    public void endTurn() {
        started = true;
        ticksInCurrentTurn = 0;
        if (entries.isEmpty()) {
            return;
        }
        advance();
        skipTurnsAlreadyTaken();
    }

    public List<UUID> drainSkippedTurns() {
        List<UUID> drained = List.copyOf(skippedTurns);
        skippedTurns.clear();
        return drained;
    }

    private void advance() {
        currentIndex++;
        wrapPastTheLastTurn();
    }

    private void wrapPastTheLastTurn() {
        if (currentIndex < entries.size()) {
            return;
        }
        currentIndex = 0;
        if (!entries.isEmpty()) {
            startNextRound();
        }
    }

    private void startNextRound() {
        round++;
        actedThisRound.clear();
        passedOverThisRound.clear();
    }

    private void skipTurnsAlreadyTaken() {
        while (!entries.isEmpty()) {
            UUID participant = entries.get(currentIndex).participant();
            if (actedThisRound.remove(participant)) {
                skippedTurns.add(participant);
            } else if (!riders.containsKey(participant) && !passedOverThisRound.contains(participant)) {
                return;
            }
            started = true;
            ticksInCurrentTurn = 0;
            advance();
        }
    }

    public void tick(int timeoutTicks) {
        if (entries.isEmpty()) {
            return;
        }
        started = true;
        ticksInCurrentTurn++;
        if (ticksInCurrentTurn >= timeoutTicks) {
            endTurn();
        }
    }

    public Optional<UUID> currentTurn() {
        return entries.isEmpty()
                ? Optional.empty()
                : Optional.of(entries.get(currentIndex).participant());
    }

    public int round() {
        return round;
    }

    public int ticksInCurrentTurn() {
        return ticksInCurrentTurn;
    }

    public int secondsRemaining(int timeoutTicks) {
        return seconds(timeoutTicks - ticksInCurrentTurn);
    }

    public static int seconds(int ticks) {
        return Math.max(0, Math.ceilDiv(ticks, TICKS_PER_SECOND));
    }

    public List<InitiativeEntry> order() {
        return List.copyOf(entries);
    }

    private int insertionPoint(InitiativeEntry entry) {
        int position = 0;
        while (position < entries.size() && !sortsBefore(entry, entries.get(position))) {
            position++;
        }
        return position;
    }

    private static boolean sortsBefore(InitiativeEntry a, InitiativeEntry b) {
        if (a.total() != b.total()) {
            return a.total() > b.total();
        }
        return a.bonus() > b.bonus();
    }

    private int indexOf(UUID participant) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).participant().equals(participant)) {
                return i;
            }
        }
        return -1;
    }
}
