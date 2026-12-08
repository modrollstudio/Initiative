package studio.modroll.initiative.turn;

import java.util.UUID;

public record InitiativeEntry(UUID participant, int total, int bonus) {}
