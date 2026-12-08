package studio.modroll.initiative.api;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import studio.modroll.critfall.api.AttackContext;
import studio.modroll.critfall.api.combat.AttackResult;
import studio.modroll.critfall.api.combat.ContestResult;

public interface ActionContext {

    ServerLevel level();

    LivingEntity actor();

    Optional<LivingEntity> target();

    Optional<Vec3> position();

    boolean isParticipant(LivingEntity entity);

    boolean areEnemies(LivingEntity a, LivingEntity b);

    List<LivingEntity> participants();

    boolean spendMovement(double blocks);

    void grantMovement(double blocks);

    void showRoll(AttackResult result, LivingEntity opponent);

    void showRoll(ContestResult result, LivingEntity opponent);

    AttackResult attack(LivingEntity target, AttackContext attack);

    Optional<AttackContext> prepareAttack(LivingEntity target, AttackContext attack);

    void teleport(LivingEntity entity, Vec3 to);

    void launch(LivingEntity target, Vec3 motion);

    Optional<JsonObject> settings();
}
