package studio.modroll.initiative.turn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TurnOrderTest {

    private static final UUID A = UUID.randomUUID();
    private static final UUID B = UUID.randomUUID();
    private static final UUID C = UUID.randomUUID();
    private static final UUID D = UUID.randomUUID();

    private static TurnOrder orderOf(InitiativeEntry... entries) {
        TurnOrder order = new TurnOrder();
        for (InitiativeEntry entry : entries) {
            order.insert(entry);
        }
        return order;
    }

    private static List<UUID> participants(TurnOrder order) {
        return order.order().stream().map(InitiativeEntry::participant).toList();
    }

    @Test
    void sortsByTotalDescending() {
        TurnOrder order =
                orderOf(new InitiativeEntry(A, 5, 0), new InitiativeEntry(B, 20, 0), new InitiativeEntry(C, 12, 0));
        assertEquals(List.of(B, C, A), participants(order));
        assertEquals(B, order.currentTurn().orElseThrow());
        assertEquals(1, order.round());
    }

    @Test
    void tieBreaksByHigherBonusThenJoinOrder() {
        TurnOrder order =
                orderOf(new InitiativeEntry(A, 15, 2), new InitiativeEntry(B, 15, 4), new InitiativeEntry(C, 15, 2));
        assertEquals(List.of(B, A, C), participants(order));
    }

    @Test
    void alliesActRightAfterTheirOwner() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        order.endTurn();
        order.insertAfter(C, A);
        order.insertAfter(D, A);
        assertEquals(List.of(A, C, D, B), participants(order));
        assertEquals(B, order.currentTurn().orElseThrow());
        order.endTurn();
        order.endTurn();
        assertEquals(C, order.currentTurn().orElseThrow());
        order.remove(C);
        assertEquals(D, order.currentTurn().orElseThrow());
    }

    @Test
    void endTurnWalksTheOrderAndWrapsIntoNextRound() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        assertEquals(A, order.currentTurn().orElseThrow());
        order.endTurn();
        assertEquals(B, order.currentTurn().orElseThrow());
        assertEquals(1, order.round());
        order.endTurn();
        assertEquals(A, order.currentTurn().orElseThrow());
        assertEquals(2, order.round());
    }

    @Test
    void timeoutTickAdvancesTheTurn() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        order.tick(3);
        order.tick(3);
        assertEquals(A, order.currentTurn().orElseThrow());
        order.tick(3);
        assertEquals(B, order.currentTurn().orElseThrow());
    }

    @Test
    void endTurnResetsTheTimeoutClock() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        order.tick(3);
        order.tick(3);
        order.endTurn();
        order.tick(3);
        order.tick(3);
        assertEquals(B, order.currentTurn().orElseThrow());
    }

    @Test
    void lateJoinerAheadOfCurrentKeepsCurrentTurn() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        order.endTurn();
        order.insert(new InitiativeEntry(C, 25, 0));
        assertEquals(List.of(C, A, B), participants(order));
        assertEquals(B, order.currentTurn().orElseThrow());
    }

    @Test
    void lateJoinerBehindCurrentActsThisRound() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        order.insert(new InitiativeEntry(C, 15, 0));
        assertEquals(List.of(A, C, B), participants(order));
        assertEquals(A, order.currentTurn().orElseThrow());
        order.endTurn();
        assertEquals(C, order.currentTurn().orElseThrow());
    }

    @Test
    void removingBeforeCurrentKeepsCurrentTurn() {
        TurnOrder order =
                orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 15, 0), new InitiativeEntry(C, 10, 0));
        order.endTurn();
        order.remove(A);
        assertEquals(List.of(B, C), participants(order));
        assertEquals(B, order.currentTurn().orElseThrow());
        assertEquals(1, order.round());
    }

    @Test
    void removingCurrentPassesTurnToNext() {
        TurnOrder order =
                orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 15, 0), new InitiativeEntry(C, 10, 0));
        order.remove(A);
        assertEquals(B, order.currentTurn().orElseThrow());
        assertEquals(1, order.round());
    }

    @Test
    void removingCurrentAtEndOfOrderWrapsIntoNextRound() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        order.endTurn();
        order.remove(B);
        assertEquals(A, order.currentTurn().orElseThrow());
        assertEquals(2, order.round());
    }

    @Test
    void removingAfterCurrentKeepsCurrentTurn() {
        TurnOrder order =
                orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 15, 0), new InitiativeEntry(C, 10, 0));
        order.remove(C);
        assertEquals(A, order.currentTurn().orElseThrow());
        assertEquals(List.of(A, B), participants(order));
    }

    @Test
    void removingLastParticipantEmptiesTheOrder() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0));
        order.remove(A);
        assertTrue(order.currentTurn().isEmpty());
        assertTrue(order.order().isEmpty());
        order.endTurn();
        order.tick(1);
        assertTrue(order.currentTurn().isEmpty());
    }

    @Test
    void removingUnknownParticipantChangesNothing() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        order.remove(D);
        assertEquals(List.of(A, B), participants(order));
        assertEquals(A, order.currentTurn().orElseThrow());
    }

    @Test
    void theCountdownRoundsUpAndStopsAtZero() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        assertEquals(10, order.secondsRemaining(200));
        order.tick(200);
        assertEquals(10, order.secondsRemaining(200));
        for (int tick = 1; tick < 21; tick++) {
            order.tick(200);
        }
        assertEquals(9, order.secondsRemaining(200));
        assertEquals(0, order.secondsRemaining(0));
    }

    @Test
    void theCountdownRestartsWhenTheTimeoutEndsTheTurn() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        for (int tick = 0; tick < 40; tick++) {
            order.tick(40);
        }
        assertEquals(B, order.currentTurn().orElseThrow());
        assertEquals(2, order.secondsRemaining(40));
    }

    @Test
    void aJoinerWhoAlreadyActedIsSkippedLaterThisRound() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 5, 0));
        order.tick(100);
        order.insertHavingActed(new InitiativeEntry(C, 10, 0));
        assertEquals(List.of(A, C, B), participants(order));
        assertEquals(A, order.currentTurn().orElseThrow());
        assertEquals(List.of(), order.drainSkippedTurns());
        order.endTurn();
        assertEquals(B, order.currentTurn().orElseThrow());
        assertEquals(List.of(C), order.drainSkippedTurns());
        assertEquals(List.of(), order.drainSkippedTurns());
        order.endTurn();
        assertEquals(A, order.currentTurn().orElseThrow());
        assertEquals(2, order.round());
        order.endTurn();
        assertEquals(C, order.currentTurn().orElseThrow());
        assertEquals(List.of(), order.drainSkippedTurns());
    }

    @Test
    void aJoinerWhoseSlotHasPassedActsNextRound() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 5, 0));
        order.endTurn();
        order.insertHavingActed(new InitiativeEntry(C, 10, 0));
        assertEquals(B, order.currentTurn().orElseThrow());
        order.endTurn();
        assertEquals(A, order.currentTurn().orElseThrow());
        order.endTurn();
        assertEquals(C, order.currentTurn().orElseThrow());
        assertEquals(2, order.round());
        assertEquals(List.of(), order.drainSkippedTurns());
    }

    @Test
    void removingTheActorOntoAJoinerWhoActedSkipsIt() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 5, 0));
        order.tick(100);
        order.insertHavingActed(new InitiativeEntry(C, 10, 0));
        order.remove(A);
        assertEquals(B, order.currentTurn().orElseThrow());
        assertEquals(List.of(C), order.drainSkippedTurns());
    }

    @Test
    void aSkipAtTheEndOfTheOrderWrapsIntoTheNextRound() {
        TurnOrder order = orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(B, 10, 0));
        order.tick(100);
        order.insertHavingActed(new InitiativeEntry(C, 1, 0));
        order.endTurn();
        order.endTurn();
        assertEquals(A, order.currentTurn().orElseThrow());
        assertEquals(2, order.round());
        assertEquals(List.of(C), order.drainSkippedTurns());
        order.endTurn();
        order.endTurn();
        assertEquals(C, order.currentTurn().orElseThrow());
    }

    @Test
    void aMountMovesToJustAfterItsRiderAndIsPassedOverQuietly() {
        TurnOrder order = orderOf(
                new InitiativeEntry(A, 20, 0),
                new InitiativeEntry(B, 15, 0),
                new InitiativeEntry(C, 12, 0),
                new InitiativeEntry(D, 5, 0));
        order.follow(B, D);
        assertEquals(List.of(A, C, D, B), participants(order));
        order.endTurn();
        order.endTurn();
        assertEquals(D, order.currentTurn().orElseThrow());
        assertTrue(order.isActing(D));
        assertTrue(order.isActing(B));
        assertFalse(order.isActing(C));
        assertEquals(B, order.mountOf(D).orElseThrow());
        order.endTurn();
        assertEquals(A, order.currentTurn().orElseThrow());
        assertEquals(2, order.round());
        assertFalse(order.isActing(B));
        assertEquals(List.of(), order.drainSkippedTurns());
    }

    @Test
    void anActingMountFollowingItsRiderHandsTheTurnOn() {
        TurnOrder order =
                orderOf(new InitiativeEntry(B, 20, 0), new InitiativeEntry(A, 15, 0), new InitiativeEntry(D, 10, 0));
        order.follow(B, D);
        assertEquals(List.of(A, D, B), participants(order));
        assertEquals(A, order.currentTurn().orElseThrow());
    }

    @Test
    void aMountTakesItsOwnTurnsAgainTheRoundAfterThePairSplits() {
        TurnOrder order =
                orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(D, 10, 0), new InitiativeEntry(B, 5, 0));
        order.follow(B, D);
        order.endTurn();
        order.stopFollowing(B);
        assertFalse(order.isActing(B));
        order.endTurn();
        assertEquals(A, order.currentTurn().orElseThrow());
        order.endTurn();
        order.endTurn();
        assertEquals(B, order.currentTurn().orElseThrow());
        assertEquals(List.of(), order.drainSkippedTurns());
    }

    @Test
    void aMountWhoseRiderLeavesIsPassedOverUntilTheNextRound() {
        TurnOrder order =
                orderOf(new InitiativeEntry(A, 20, 0), new InitiativeEntry(D, 10, 0), new InitiativeEntry(B, 5, 0));
        order.follow(B, D);
        order.endTurn();
        order.remove(D);
        assertEquals(A, order.currentTurn().orElseThrow());
        assertEquals(2, order.round());
        order.endTurn();
        assertEquals(B, order.currentTurn().orElseThrow());
    }
}
