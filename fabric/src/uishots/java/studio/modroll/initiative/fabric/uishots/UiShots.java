package studio.modroll.initiative.fabric.uishots;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import java.util.random.RandomGenerator;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import studio.modroll.critfall.api.RollService;
import studio.modroll.critfall.api.dice.DiceRoller;
import studio.modroll.initiative.action.BuiltinActions;
import studio.modroll.initiative.client.VanillaHud;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.hud.TurnOrderClientCache;
import studio.modroll.initiative.roll.RollAnimationClientCache;
import studio.modroll.initiative.ui.ActionBarLayout;
import studio.modroll.initiative.ui.ActionUiClientCache;
import studio.modroll.initiative.ui.ActionUiSnapshot;
import studio.modroll.initiative.ui.client.ActionBarRenderer;
import studio.modroll.initiative.ui.client.ActionUiInput;

/**
 * The fight screenshot run for development ({@code ./gradlew :fabric:runUiShots}). In a flat world the player starts a
 * fight with two husks at each GUI size, shoots the HUD through a turn, saves to {@code initiative.uishots.dir} and quits.
 */
public final class UiShots implements ClientModInitializer {

    private record Size(int guiWidth, int guiHeight) {

        String label() {
            return guiWidth + "x" + guiHeight;
        }
    }

    private static final List<Size> SIZES = List.of(new Size(426, 240), new Size(480, 270));
    private static final int GUI_SCALE = 3;
    private static final int GROUND = -60;
    private static final int SETTLE = 20;
    private static final int TOAST_AND_CHAT_FADE = 220;
    private static final int WAIT_TIMEOUT_TICKS = 600;

    private final Deque<IntPredicate> steps = new ArrayDeque<>();
    private int ticksOnStep;
    private Size size = SIZES.getFirst();
    private Path directory;

    @Override
    public void onInitializeClient() {
        directory = Path.of(System.getProperty("initiative.uishots.dir"));
        waitFor("the title screen", () -> minecraft().getOverlay() == null && minecraft().screen != null);
        then(UiShots::quietOptions);
        then(UiShots::createWorld);
        waitFor("the world", () -> minecraft().player != null && minecraft().screen == null);
        for (String command : List.of(
                "gamerule sendCommandFeedback false",
                "gamerule doMobSpawning false",
                "time set 6000",
                "weather clear",
                "gamemode survival @p")) {
            then(() -> command(command));
        }
        waitTicks(SETTLE);
        SIZES.forEach(this::fight);
        waitTicks(SETTLE);
        then(() -> minecraft().stop());
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
    }

    private void fight(Size fightSize) {
        then(() -> size = fightSize);
        waitTicks(5);
        then(() -> onServer(UiShots::startFight));
        waitFor(
                "your turn",
                () -> ActionUiClientCache.current().isPresent()
                        && TurnOrderClientCache.current().isPresent());
        waitTicks(SETTLE * 2);
        shot("your_turn");

        then(ActionUiInput::openPanel);
        then(() -> pointAtButton(BuiltinActions.DASH));
        waitTicks(3);
        shot("panel_tooltip");

        then(() -> ActionUiInput.choose(entry(BuiltinActions.ATTACK)));
        waitFor("the targeting prompt", () -> VanillaHud.overlayMessage()
                .filter(message -> message.getContents() instanceof TranslatableContents contents
                        && contents.getKey().equals("initiative.ui.target_ready"))
                .isPresent());
        waitTicks(2);
        shot("targeting");

        then(() -> onServer(level -> RollService.setRoller(new DiceRoller(d20s(15)))));
        then(() -> KeyMapping.click(minecraft().options.keyAttack.getDefaultKey()));
        waitFor(
                "the dice",
                () -> RollAnimationClientCache.tumbling(Util.getMillis(), InitiativeConfig.rollAnimation()));
        waitTicks(2);
        shot("dice");
        waitTicks(SETTLE + 5);
        shot("readout");

        then(ActionUiInput::openPanel);
        then(() -> pointAtButton(BuiltinActions.ATTACK));
        waitTicks(3);
        shot("panel_greyed");
        then(() -> minecraft().setScreen(null));

        then(() -> command("bossbar add initiative:shots \"Husk Matriarch\""));
        then(() -> command("bossbar set initiative:shots players @a"));
        waitTicks(5);
        shot("boss_bar");
        then(() -> command("bossbar remove initiative:shots"));

        then(() -> minecraft().setScreen(new InventoryScreen(minecraft().player)));
        waitTicks(3);
        shot("inventory");
        then(() -> minecraft().setScreen(null));

        then(() -> onServer(level -> RollService.resetRoller()));
        then(() -> command("kill @e[type=minecraft:husk]"));
        waitFor("the fight to end", () -> TurnOrderClientCache.current().isEmpty());
        then(() -> command("kill @e[type=minecraft:item]"));
        // The kill's advancement toast and chat lines fade before the next fight.
        waitTicks(TOAST_AND_CHAT_FADE);
    }

    /** Husks at two and four blocks, the player looking at the near one and rolling highest. */
    private static void startFight(ServerLevel level) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
        player.teleportTo(level, 0.5, GROUND, 0.5, 0.0F, 10.0F);
        Husk near = husk(level, 0.5, 2.5);
        husk(level, 2.5, 4.5);
        RollService.setRoller(new DiceRoller(d20s(20, 1, 1)));
        near.hurt(level.damageSources().playerAttack(player), 1.0F);
    }

    private static Husk husk(ServerLevel level, double x, double z) {
        Husk husk = EntityType.HUSK.create(level);
        husk.moveTo(x, GROUND, z, 180.0F, 0.0F);
        husk.setNoAi(true);
        level.addFreshEntity(husk);
        return husk;
    }

    /** Each d20 in turn, then the last one again; every other die rolls a 1. */
    private static RandomGenerator d20s(int... naturals) {
        return new RandomGenerator() {
            private int next;

            @Override
            public long nextLong() {
                return 0L;
            }

            @Override
            public int nextInt(int bound) {
                return bound == 20 ? naturals[Math.min(next++, naturals.length - 1)] - 1 : 0;
            }
        };
    }

    private static ActionUiSnapshot.Entry entry(ResourceLocation id) {
        return ActionUiClientCache.current()
                .flatMap(snapshot -> snapshot.entry(id))
                .orElseThrow();
    }

    private static void pointAtButton(ResourceLocation id) {
        ActionUiSnapshot snapshot = ActionUiClientCache.current().orElseThrow();
        Window window = minecraft().getWindow();
        ActionBarLayout.Slot slot = ActionBarRenderer.layout(
                        window.getGuiScaledWidth(), window.getGuiScaledHeight(), snapshot)
                .slots()
                .get(snapshot.entries().indexOf(entry(id)));
        double scale = window.getGuiScale();
        set(MouseHandler.class, minecraft().mouseHandler, "xpos", (slot.x() + slot.width() / 2.0) * scale);
        set(
                MouseHandler.class,
                minecraft().mouseHandler,
                "ypos",
                (slot.y() + ActionBarLayout.CELL_HEIGHT / 2.0) * scale);
    }

    private void tick() {
        forceSize();
        if (minecraft().mouseHandler.isMouseGrabbed()) {
            minecraft().mouseHandler.releaseMouse();
        }
        // Checks asks for a character on joining; the fight doesn't need one.
        if (minecraft().screen != null
                && minecraft().screen.getClass().getSimpleName().equals("CharacterCreationScreen")) {
            minecraft().setScreen(null);
        }
        IntPredicate step = steps.peek();
        if (step != null && step.test(ticksOnStep++)) {
            steps.poll();
            ticksOnStep = 0;
        }
    }

    /** Tiling window managers resize the window; forcing the size every tick keeps the GUI at the size being shot. */
    private void forceSize() {
        Window window = minecraft().getWindow();
        int width = size.guiWidth() * GUI_SCALE;
        int height = size.guiHeight() * GUI_SCALE;
        if (window.getWidth() == width && window.getHeight() == height && window.getScreenWidth() == width) {
            return;
        }
        set(Window.class, window, "width", width);
        set(Window.class, window, "framebufferWidth", width);
        set(Window.class, window, "height", height);
        set(Window.class, window, "framebufferHeight", height);
        minecraft().resizeDisplay();
    }

    /** Written on the IO pool, as vanilla's screenshots are, so the client thread doesn't stall behind the server. */
    private void shot(String name) {
        then(() -> {
            Window window = minecraft().getWindow();
            if (window.getGuiScaledWidth() != size.guiWidth() || window.getGuiScaledHeight() != size.guiHeight()) {
                throw new IllegalStateException("UI shots wanted " + size.label() + " but the GUI is "
                        + window.getGuiScaledWidth() + "x" + window.getGuiScaledHeight());
            }
            Path file = directory.resolve(size.label() + "_" + name + ".png");
            NativeImage image = Screenshot.takeScreenshot(minecraft().getMainRenderTarget());
            Util.ioPool().execute(() -> {
                try (image) {
                    Files.createDirectories(directory);
                    image.writeToFile(file);
                } catch (IOException e) {
                    throw new UncheckedIOException("Could not save " + file, e);
                }
            });
        });
    }

    private void then(Runnable action) {
        steps.add(tick -> {
            action.run();
            return true;
        });
    }

    private void waitTicks(int ticks) {
        steps.add(tick -> tick >= ticks);
    }

    private void waitFor(String what, BooleanSupplier condition) {
        steps.add(tick -> {
            if (condition.getAsBoolean()) {
                return true;
            }
            if (tick > WAIT_TIMEOUT_TICKS) {
                throw new IllegalStateException("UI shots timed out waiting for " + what);
            }
            return false;
        });
    }

    private static void quietOptions() {
        Minecraft minecraft = minecraft();
        minecraft.options.pauseOnLostFocus = false;
        minecraft.options.onboardAccessibility = false;
        minecraft.options.enableVsync().set(false);
        minecraft.getWindow().updateVsync(false);
        minecraft.options.guiScale().set(GUI_SCALE);
        minecraft.options.tutorialStep = TutorialSteps.NONE;
        minecraft.getTutorial().setStep(TutorialSteps.NONE);
        minecraft.resizeDisplay();
    }

    private static void createWorld() {
        String world = "hudshots" + System.currentTimeMillis();
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        LevelSettings settings = new LevelSettings(
                world, GameType.SURVIVAL, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT);
        minecraft()
                .createWorldOpenFlows()
                .createFreshLevel(
                        world,
                        settings,
                        new WorldOptions(1L, false, false),
                        registries -> registries
                                .registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT)
                                .value()
                                .createWorldDimensions(),
                        new TitleScreen());
    }

    private static void onServer(Consumer<ServerLevel> action) {
        MinecraftServer server = minecraft().getSingleplayerServer();
        server.execute(() -> action.accept(server.getLevel(Level.OVERWORLD)));
    }

    private static void command(String command) {
        MinecraftServer server = minecraft().getSingleplayerServer();
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    private static void set(Class<?> owner, Object target, String name, Object value) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("UI shots cannot set " + owner.getSimpleName() + "." + name, e);
        }
    }

    private static Minecraft minecraft() {
        return Minecraft.getInstance();
    }
}
