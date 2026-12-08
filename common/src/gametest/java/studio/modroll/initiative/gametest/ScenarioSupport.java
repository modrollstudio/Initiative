package studio.modroll.initiative.gametest;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import studio.modroll.critfall.api.RollService;
import studio.modroll.critfall.api.dice.DiceRoller;
import studio.modroll.initiative.action.ActionEconomy.AttackStatus;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.ChecksConfig;
import studio.modroll.initiative.config.CoverConfig;
import studio.modroll.initiative.config.GrappleConfig;
import studio.modroll.initiative.config.RollAnimationConfig;

final class ScenarioSupport {

    static final ActionConfig ACTIONS_OFF = TestConfigs.actions()
            .with("enabled", false)
            .with("movement_budget_blocks", 6.0)
            .with("end_turn_when_spent", true)
            .with("hide_observer_perception_bonus", 10)
            .build();

    static final CoverConfig COVER_OFF = TestConfigs.cover()
            .with("enabled", false)
            .with("block_placement_costs_movement", false)
            .build();

    static final GrappleConfig GRAPPLE_DEFAULT = TestConfigs.grapple().build();

    static final ChecksConfig CHECKS_OFF =
            TestConfigs.checks().with("enabled", false).build();

    static final int[] ACTOR_WINS_CONTEST = {15, 5};
    static final int[] ACTOR_LOSES_CONTEST = {5, 15};

    static final RollAnimationConfig ANIMATION_ON = TestConfigs.rollAnimation().build();

    private ScenarioSupport() {}

    static void cleanUpWhenDone(GameTestHelper helper, Runnable cleanUp) {
        testInfo(helper).addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {}

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                cleanUp.run();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                cleanUp.run();
            }

            @Override
            public void testAddedForRerun(GameTestInfo old, GameTestInfo rerun, GameTestRunner runner) {}
        });
    }

    /** Vanilla keeps the field private and only NeoForge opens it, while this code compiles against vanilla. */
    private static GameTestInfo testInfo(GameTestHelper helper) {
        try {
            Field field = GameTestHelper.class.getDeclaredField("testInfo");
            field.setAccessible(true);
            return (GameTestInfo) field.get(helper);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void clearKnockback(LivingEntity entity) {
        entity.setDeltaMovement(0.0, 0.0, 0.0);
    }

    static void discardLeftoverHostilesNearby(GameTestHelper helper) {
        discardLeftoverNearby(helper, mob -> mob instanceof Enemy);
    }

    static void discardLeftoverMobsNearby(GameTestHelper helper) {
        discardLeftoverNearby(helper, mob -> true);
    }

    private static void discardLeftoverNearby(GameTestHelper helper, Predicate<Mob> which) {
        Vec3 center = helper.absoluteVec(new Vec3(2, 1, 2));
        AABB sweep = AABB.ofSize(center, 40, 40, 40);
        for (Mob mob : helper.getLevel().getEntitiesOfClass(Mob.class, sweep, which)) {
            mob.discard();
        }
    }

    static Player spawnPlayer(GameTestHelper helper, double x, double z) {
        return spawnPlayer(helper, x, z, GameType.SURVIVAL);
    }

    static Player spawnPlayer(GameTestHelper helper, double x, double z, GameType gameType) {
        Player player = helper.makeMockPlayer(gameType);
        Vec3 pos = helper.absoluteVec(new Vec3(x, 1, z));
        player.moveTo(pos.x, pos.y, pos.z, 0, 0);
        helper.getLevel().addFreshEntity(player);
        return player;
    }

    static Husk spawnHusk(GameTestHelper helper, int x, int z) {
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(x, 1, z));
        husk.setNoAi(true);
        return husk;
    }

    static Husk spawnHuskWithAi(GameTestHelper helper, int x, int z) {
        return helper.spawn(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    static void formEncounter(GameTestHelper helper, Player player, List<Integer> naturals, Mob... mobs) {
        forceNaturals(helper, naturals, () -> {
            for (Mob mob : mobs) {
                mob.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0f);
            }
        });
    }

    static void formFocusFire(GameTestHelper helper, List<Integer> naturals, Player first, Player second, Mob target) {
        forceNaturals(helper, naturals, () -> {
            target.hurt(helper.getLevel().damageSources().playerAttack(first), 1.0f);
            target.invulnerableTime = 0;
            target.hurt(helper.getLevel().damageSources().playerAttack(second), 1.0f);
        });
    }

    static ScriptedDice forceCountedDice(boolean max) {
        ScriptedDice dice = new ScriptedDice();
        RollService.setRoller(new DiceRoller(new RandomGenerator() {
            @Override
            public long nextLong() {
                throw new IllegalStateException("forced dice must only draw bounded ints");
            }

            @Override
            public int nextInt(int bound) {
                if (bound == 20) {
                    dice.d20Draws++;
                }
                return max ? bound - 1 : 0;
            }
        }));
        return dice;
    }

    static ScriptedDice forceD20Faces(int... faces) {
        ScriptedDice dice = new ScriptedDice();
        Queue<Integer> queue = new ArrayDeque<>();
        for (int face : faces) {
            queue.add(face);
        }
        RollService.setRoller(new DiceRoller(new RandomGenerator() {
            @Override
            public long nextLong() {
                throw new IllegalStateException("forced dice must only draw bounded ints");
            }

            @Override
            public int nextInt(int bound) {
                if (bound != 20) {
                    return bound - 1;
                }
                dice.d20Draws++;
                Integer face = queue.poll();
                if (face == null) {
                    throw new IllegalStateException("scripted d20 faces exhausted");
                }
                return face - 1;
            }
        }));
        return dice;
    }

    static final class ScriptedDice {
        int d20Draws;
    }

    static void requireAttack(GameTestHelper helper, AttackStatus actual, AttackStatus expected, String what) {
        if (actual != expected) {
            helper.fail(what + " must be " + expected + " but was " + actual);
        }
    }

    static void forceNaturals(GameTestHelper helper, List<Integer> naturals, Runnable action) {
        Queue<Integer> queue = new ArrayDeque<>(naturals);
        RollService.setRoller(new DiceRoller(new RandomGenerator() {
            @Override
            public long nextLong() {
                throw new IllegalStateException("forced dice must only draw bounded ints");
            }

            @Override
            public int nextInt(int bound) {
                Integer natural = queue.poll();
                if (natural == null) {
                    throw new IllegalStateException("an unexpected roll drew from the scripted dice");
                }
                return natural - 1;
            }
        }));
        try {
            action.run();
        } finally {
            RollService.resetRoller();
        }
        if (!queue.isEmpty()) {
            helper.fail("scripted dice left over: expected " + naturals.size() + " initiative rolls");
        }
    }
}
