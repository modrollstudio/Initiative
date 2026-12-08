package studio.modroll.initiative.api;

import java.util.Optional;
import studio.modroll.critfall.api.combat.AttackResult;

public record ActionResult(ActionStatus status, boolean succeeded, Optional<AttackResult> attack) {

    public static ActionResult performed() {
        return performed(true);
    }

    public static ActionResult performed(boolean succeeded) {
        return new ActionResult(ActionStatus.PERFORMED, succeeded, Optional.empty());
    }

    public static ActionResult attacked(AttackResult result) {
        return new ActionResult(ActionStatus.PERFORMED, result.isHit(), Optional.of(result));
    }

    public static ActionResult rejected(ActionStatus status) {
        return new ActionResult(status, false, Optional.empty());
    }

    public boolean isPerformed() {
        return status == ActionStatus.PERFORMED;
    }
}
