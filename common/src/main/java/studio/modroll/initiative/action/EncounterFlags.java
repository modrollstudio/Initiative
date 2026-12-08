package studio.modroll.initiative.action;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class EncounterFlags {

    private final Set<UUID> dodging = new HashSet<>();
    private final Set<UUID> disengaged = new HashSet<>();
    private final Map<UUID, UUID> helpAdvantageByAlly = new HashMap<>();
    private final Set<UUID> reactionUsed = new HashSet<>();
    private final Set<UUID> hidden = new HashSet<>();
    private final Map<UUID, Integer> stealthByHider = new HashMap<>();
    private final Map<UUID, UUID> grappledBy = new HashMap<>();

    public boolean isDodging(UUID participant) {
        return dodging.contains(participant);
    }

    public boolean isDisengaged(UUID participant) {
        return disengaged.contains(participant);
    }

    public boolean hasHelpAdvantage(UUID ally) {
        return helpAdvantageByAlly.containsKey(ally);
    }

    public void setDodging(UUID participant) {
        dodging.add(participant);
    }

    public void setDisengaged(UUID participant) {
        disengaged.add(participant);
    }

    public void grantHelpAdvantage(UUID ally, UUID helper) {
        helpAdvantageByAlly.put(ally, helper);
    }

    public boolean consumeHelpAdvantage(UUID ally) {
        return helpAdvantageByAlly.remove(ally) != null;
    }

    public boolean reactionAvailable(UUID participant) {
        return !reactionUsed.contains(participant);
    }

    public void useReaction(UUID participant) {
        reactionUsed.add(participant);
    }

    public boolean isHidden(UUID participant) {
        return hidden.contains(participant);
    }

    public void setHidden(UUID participant) {
        hidden.add(participant);
        stealthByHider.remove(participant);
    }

    public void setHidden(UUID participant, int stealthTotal) {
        hidden.add(participant);
        stealthByHider.put(participant, stealthTotal);
    }

    public Map<UUID, Integer> hiddenStealth() {
        return Map.copyOf(stealthByHider);
    }

    public boolean anyHidden() {
        return !hidden.isEmpty();
    }

    public boolean consumeHidden(UUID participant) {
        stealthByHider.remove(participant);
        return hidden.remove(participant);
    }

    public void breakHidden(UUID participant) {
        hidden.remove(participant);
        stealthByHider.remove(participant);
    }

    public boolean isGrappled(UUID participant) {
        return grappledBy.containsKey(participant);
    }

    public Optional<UUID> grapplerOf(UUID participant) {
        return Optional.ofNullable(grappledBy.get(participant));
    }

    public void setGrappled(UUID target, UUID grappler) {
        grappledBy.put(target, grappler);
    }

    public void releaseGrapple(UUID target) {
        grappledBy.remove(target);
    }

    public Map<UUID, UUID> grapples() {
        return Map.copyOf(grappledBy);
    }

    public void beginTurn(UUID actor) {
        dodging.remove(actor);
        disengaged.remove(actor);
        helpAdvantageByAlly.values().removeIf(helper -> helper.equals(actor));
        reactionUsed.remove(actor);
    }

    public void remove(UUID participant) {
        dodging.remove(participant);
        disengaged.remove(participant);
        helpAdvantageByAlly.remove(participant);
        helpAdvantageByAlly.values().removeIf(helper -> helper.equals(participant));
        reactionUsed.remove(participant);
        hidden.remove(participant);
        stealthByHider.remove(participant);
        grappledBy.remove(participant);
        grappledBy.values().removeIf(grappler -> grappler.equals(participant));
    }
}
