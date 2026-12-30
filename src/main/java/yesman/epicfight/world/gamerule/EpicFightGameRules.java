package yesman.epicfight.world.gamerule;

import com.google.common.base.CaseFormat;
import com.google.common.collect.ImmutableMap;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.Level;
import yesman.epicfight.platform.neoforged.common.ModConfigSpec;
import yesman.epicfight.skill.SkillSlots;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class EpicFightGameRules {
	public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> GLOBAL_STUN = create(
			  "globalStun"
			, GameRuleCategory.MOBS
			, configBuilder -> configBuilder.define("default_gamerule.globalStun", true)
			, RuleType.BOOLEAN
			, false
	);
	
	public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> KEEP_SKILLS = create(
			  "keepSkills"
			, GameRuleCategory.PLAYER
			, configBuilder -> configBuilder.define("default_gamerule.keepSkills", true)
			, RuleType.BOOLEAN
			, false
	);
	
	public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> HAS_FALL_ANIMATION = create(
			  "hasFallAnimation"
			, GameRuleCategory.PLAYER
			, configBuilder -> configBuilder.define("default_gamerule.hasFallAnimation", true)
			, RuleType.BOOLEAN
			, true
	);
	
	public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> DISABLE_ENTITY_UI = create(
			  "disableEntityUI"
			, GameRuleCategory.MISC
			, configBuilder -> configBuilder.define("default_gamerule.disapleEntityUI", false)
			, RuleType.BOOLEAN
			, true
	);
	
	public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> CAN_SWITCH_PLAYER_MODE = create(
			  "canSwitchPlayerMode"
			, GameRuleCategory.PLAYER
			, configBuilder -> configBuilder.define("default_gamerule.canSwitchPlayerMode", true)
			, RuleType.BOOLEAN
			, true
	);
	
	public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> STIFF_COMBO_ATTACKS = create(
			  "stiffComboAttacks"
			, GameRuleCategory.PLAYER
			, configBuilder -> configBuilder.define("default_gamerule.stiffComboAttacks", true)
			, RuleType.BOOLEAN
			, true
	);
	
	public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> NO_MOBS_IN_BOSSFIGHT = create(
			  "noMobsInBossfight"
			, GameRuleCategory.SPAWNING
			, configBuilder -> configBuilder.define("default_gamerule.noMobsInBossfight", true)
			, RuleType.BOOLEAN
			, true
	);
	
	public static final ConfigurableGameRule<Integer, ModConfigSpec.IntValue> INITIAL_PLAYER_MODE = create(
			  "initialMode"
			, GameRuleCategory.PLAYER
			, configBuilder -> configBuilder.comment("0 = vanilla, 1 = epicfight").defineInRange("default_gamerule.initialMode", 1, 0, 1)
			, RuleType.integer(0, 1)
			, true
	);
	
	public static final ConfigurableGameRule<Integer, ModConfigSpec.IntValue> WEIGHT_PENALTY = EpicFightGameRules.create(
			  "weightPenalty"
			, GameRuleCategory.PLAYER
			, configBuilder -> configBuilder.defineInRange("default_gamerule.weightPenalty", 100, 0, 100)
			, RuleType.integer(0, 100)
			, true
	);
	
	public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> EPIC_DROP = EpicFightGameRules.create(
			  "epicDrop"
			, GameRuleCategory.DROPS
			, configBuilder -> configBuilder.define("default_gamerule.epicDrop", false)
			, RuleType.BOOLEAN
			, true
	);
	
	public static final ConfigurableGameRule<Integer, ModConfigSpec.IntValue> SKILL_REPLACE_COOLDOWN = EpicFightGameRules.create(
			  "skillReplaceCooldown"
			, GameRuleCategory.PLAYER
			, configBuilder -> configBuilder.defineInRange("default_gamerule.skillReplaceCooldown", 6000, 0, Integer.MAX_VALUE)
			, RuleType.integer(0, Integer.MAX_VALUE)
			, true
	);

    public static final ConfigurableGameRule<Boolean, ModConfigSpec.BooleanValue> ALLOW_VANILLA_MELEE = EpicFightGameRules.create(
        "allowVanillaMelee"
        , GameRuleCategory.PLAYER
        , configBuilder -> configBuilder.define("default_gamerule.allow_vanilla_melee", true)
        , RuleType.BOOLEAN
        , true
    );

    /// Maximum number of passive skills a player may have equipped at once. Default 3 preserves
    /// the legacy hard cap. Upper bound is [SkillSlots#CORE_PASSIVE_SLOT_COUNT] because that's how
    /// many passive `SkillSlots` enum constants this mod actually declares; raising past that has
    /// no effect.
    public static final ConfigurableGameRule<Integer, ModConfigSpec.IntValue> MAX_PASSIVE_SKILLS = EpicFightGameRules.create(
          "maxPassiveSkills"
        , GameRuleCategory.PLAYER
        , configBuilder -> configBuilder.defineInRange("default_gamerule.maxPassiveSkills", 3, 0, SkillSlots.CORE_PASSIVE_SLOT_COUNT)
        , RuleType.integer(0, SkillSlots.CORE_PASSIVE_SLOT_COUNT)
        , true
    );

	public static final Map<String, ConfigurableGameRule<?, ?>> GAME_RULES = ImmutableMap.<String, ConfigurableGameRule<?, ?>>builder()
			.put("globalStun", GLOBAL_STUN)
			.put("keepSkills", KEEP_SKILLS)
			.put("hasFallAnimation", HAS_FALL_ANIMATION)
			.put("disableEntityUI", DISABLE_ENTITY_UI)
			.put("canSwitchPlayerMode", CAN_SWITCH_PLAYER_MODE)
			.put("stiffComboAttacks", STIFF_COMBO_ATTACKS)
			.put("noMobsInBossfight", NO_MOBS_IN_BOSSFIGHT)
			.put("initialMode", INITIAL_PLAYER_MODE)
			.put("weightPenalty", WEIGHT_PENALTY)
			.put("epicDrop", EPIC_DROP)
			.put("skillReplaceCooldown", SKILL_REPLACE_COOLDOWN)
            .put("allowVanillaMelee", ALLOW_VANILLA_MELEE)
            .put("maxPassiveSkills", MAX_PASSIVE_SKILLS)
			.build();
	

    public static void registerGameRules(BiConsumer<MinecraftServer, KeyValuePair<?>> sync) {
        GAME_RULES.values().forEach(rule -> rule.registerGameRule(sync));
    }

    public static <Type, Config extends ModConfigSpec.ConfigValue<Type>> ConfigurableGameRule<Type, Config> create(
        String ruleName, GameRuleCategory ruleCategory, Function<ModConfigSpec.Builder, Config> configDefinition,
        RuleType<Type> ruleType, boolean synchronize
    ) {
        return new ConfigurableGameRule<>(ruleName, ruleCategory, configDefinition, ruleType, synchronize);
    }

    public static final class ConfigurableGameRule<Type, Config extends ModConfigSpec.ConfigValue<Type>> {
        private final String ruleName;
        private final GameRuleCategory ruleCategory;
        private final Function<ModConfigSpec.Builder, Config> configDefinition;
        private final RuleType<Type> ruleType;
        private final boolean synchronize;
        private Config configValueHolder;
        private FabricGameRule<Type> rule;

        private ConfigurableGameRule(
            String ruleName, GameRuleCategory ruleCategory, Function<ModConfigSpec.Builder, Config> configDefinition,
            RuleType<Type> ruleType, boolean synchronize
        ) {
            this.ruleName = ruleName;
            this.ruleCategory = ruleCategory;
            this.configDefinition = configDefinition;
            this.ruleType = ruleType;
            this.synchronize = synchronize;
        }

        private void registerGameRule(BiConsumer<MinecraftServer, KeyValuePair<?>> sync) {
            var id = Identifier.fromNamespaceAndPath("epicfight", CaseFormat.LOWER_CAMEL.to(CaseFormat.LOWER_UNDERSCORE, ruleName));
            rule = new FabricGameRule<>(id, ruleCategory, ruleType.builder().apply(configValueHolder.get()),
                synchronize ? (server, value) -> sync.accept(server, new KeyValuePair<>(this, value)) : null);
        }

        public boolean shouldSync() {
            return synchronize;
        }

        public KeyValuePair<Type> syncValue(Level level) {
            return new KeyValuePair<>(this, getRuleValue(level));
        }

        public void defineConfig(ModConfigSpec.Builder builder) {
            configValueHolder = configDefinition.apply(builder);
        }

        public String getRuleName() {
            return ruleName;
        }

        public GameRule<Type> getRuleKey() {
            return rule.key();
        }

        public Config getConfigHolder() {
            return configValueHolder;
        }

        public Type getRuleValue(Level level) {
            return rule.get(level);
        }

        public void copyClientValue(Level previous, Level current) {
            rule.applyFromServer(current, rule.get(previous));
        }

        public KeyValuePair<Type> readValue(ByteBuf buffer) {
            return new KeyValuePair<>(this, ruleType.codec().decode(buffer));
        }
    }

    public record RuleType<T>(Function<T, GameRuleBuilder<T>> builder, StreamCodec<ByteBuf, T> codec) {
        private static final RuleType<Boolean> BOOLEAN = new RuleType<>(GameRuleBuilder::forBoolean, ByteBufCodecs.BOOL);

        private static RuleType<Integer> integer(int min, int max) {
            return new RuleType<>(value -> GameRuleBuilder.forInteger(Math.clamp(value, min, max)).range(min, max),
                ByteBufCodecs.INT);
        }
    }

    public record KeyValuePair<T>(ConfigurableGameRule<T, ?> gamerule, T value) {
        public void writeValue(ByteBuf buffer) {
            gamerule.ruleType.codec().encode(buffer, value);
        }

        public void applyClient(Level level) {
            gamerule.rule.applyFromServer(level, value);
        }
    }
}
