package studio.modroll.initiative.checks;

import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.checks.api.Ability;
import studio.modroll.checks.api.ChecksApi;
import studio.modroll.checks.api.ContestRoll;
import studio.modroll.checks.api.OpenRoll;
import studio.modroll.checks.api.Skill;
import studio.modroll.critfall.api.combat.ContestResult;
import studio.modroll.critfall.api.dice.RollDetail;

// Names Checks types, so call it only behind ChecksIntegration.enabled() or active().
public final class ChecksBridge {

    public record Rolled(RollDetail roll, int total) {}

    private static final ResourceLocation ATHLETICS = skillId("athletics");
    private static final ResourceLocation ACROBATICS = skillId("acrobatics");
    private static final ResourceLocation STEALTH = skillId("stealth");
    private static final ResourceLocation PERCEPTION = skillId("perception");

    private ChecksBridge() {}

    static boolean skillsLoaded() {
        return Stream.of(ATHLETICS, ACROBATICS, STEALTH, PERCEPTION)
                .allMatch(id -> ChecksApi.skill(id).isPresent());
    }

    public static Optional<ContestResult> athleticsContest(LivingEntity attacker, LivingEntity defender) {
        return rolled(ChecksApi.contest(attacker, skill(ATHLETICS), defender, athleticsOrAcrobatics(defender)));
    }

    public static Optional<ContestResult> escapeContest(LivingEntity escaper, LivingEntity grappler) {
        return rolled(ChecksApi.contest(escaper, athleticsOrAcrobatics(escaper), grappler, skill(ATHLETICS)));
    }

    public static Optional<Rolled> stealthCheck(LivingEntity hider) {
        OpenRoll stealth = ChecksApi.roll(hider, skill(STEALTH));
        if (stealth.canceled()) {
            return Optional.empty();
        }
        return Optional.of(new Rolled(
                RollDetail.of(stealth.mode(), stealth.result()),
                stealth.result().total()));
    }

    static void addRestBlocker() {
        ChecksApi.addRestBlocker(ChecksIntegration::blocksShortRest);
    }

    public static int dexterityModifier(LivingEntity entity) {
        return ChecksApi.abilityModifier(entity, Ability.DEXTERITY);
    }

    public static int passivePerception(LivingEntity watcher) {
        return ChecksApi.passiveScore(watcher, skill(PERCEPTION));
    }

    static int attacksPerAction(LivingEntity creature) {
        return ChecksApi.attacksPerAction(creature);
    }

    private static Skill athleticsOrAcrobatics(LivingEntity entity) {
        Skill athletics = skill(ATHLETICS);
        Skill acrobatics = skill(ACROBATICS);
        return ChecksApi.skillModifier(entity, acrobatics) > ChecksApi.skillModifier(entity, athletics)
                ? acrobatics
                : athletics;
    }

    private static Optional<ContestResult> rolled(ContestRoll contest) {
        return contest.canceled() ? Optional.empty() : Optional.of(contest.result());
    }

    private static Skill skill(ResourceLocation id) {
        return ChecksApi.skill(id).orElseThrow();
    }

    private static ResourceLocation skillId(String path) {
        return ResourceLocation.fromNamespaceAndPath(ChecksIntegration.MOD_ID, path);
    }
}
