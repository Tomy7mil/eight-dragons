package dragonskills;

import dragonskills.effect.Memory;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/** Experience, buying and forgetting skills, and the attributes that they give. Server side. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class Progress {
    /** Of what is beyond enough of one kind within {@link #WINDOW} ticks, see {@link Lesson}. */
    private static final float ENOUGH = 60, TIRED = 0.15F;
    private static final int WINDOW = 12000;

    private Progress() {
    }

    public static SkillData data(Player player) {
        return player.getData(DragonSkills.DATA);
    }

    /** @param kind what gave it, to stop farms and to say it on the screen: the name of a {@link Lesson}, with more words after it if they are to be told apart; null for what cannot be farmed */
    public static void gain(@Nullable Player someone, @Nullable String kind, float amount) {
        gain(someone, kind, amount, 1);
    }

    /** @param count how many things were done at once */
    public static void gain(@Nullable Player someone, @Nullable String kind, float amount, int count) {
        if (!(someone instanceof ServerPlayer player) || player instanceof FakePlayer || player.isCreative() || player.isSpectator() || amount <= 0) return;
        Lesson lesson = Lesson.of(kind);
        if (lesson == Lesson.SEAL) dragonskills.effect.WarriorWay.seal(player);
        if (kind != null) amount = Memory.of(player).tire(kind, amount, player.level().getGameTime(), lesson == null ? ENOUGH : lesson.enough, TIRED, WINDOW);
        if (Skill.STORYTELLER.has(player) && (lesson == Lesson.EXPLORE || lesson == Lesson.STORY || lesson == Lesson.TRADE || lesson == Lesson.ERRAND || lesson == Lesson.DEED)) amount *= 1 + Skill.STORYTELLER.percent(player);
        give(player, net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new XpEvent(player, kind, amount, count)).amount());
    }

    /** For other mods: somebody did something that teaches. Doing it over and over is worth less and less. @param kind a word of its own for every kind of thing */
    public static void teach(@Nullable Player player, String kind, float amount) {
        gain(player, kind, amount);
    }

    public static void give(ServerPlayer player, float amount) {
        SkillData data = data(player);
        if (data.level() >= SkillData.maxLevel()) return;
        // in silence: whoever wants to know opens the tree
        player.setData(DragonSkills.DATA, data.gain(amount));
    }

    public static void set(ServerPlayer player, SkillData data) {
        player.setData(DragonSkills.DATA, data);
        apply(player);
    }

    public static void buy(ServerPlayer player, String id) {
        Skill skill = Skill.byId(id);
        SkillData data = data(player);
        if (skill == null || player.isSpectator() || !data.canBuy(skill)) return;
        set(player, data.with(skill, data.rank(skill) + 1));
        player.level().playSound(null, player, DragonSkills.chime(skill.isGreat() ? "master" : "learn").value(), SoundSource.PLAYERS, 0.8F, skill.isGreat() ? 1 : 1 + 0.05F * data.rank(skill));
    }

    public static void forget(ServerPlayer player) {
        SkillData data = data(player);
        int cost = data.forgetCost();
        if (cost == 0 || !player.isCreative() && player.experienceLevel < cost) return;
        if (!player.isCreative()) player.giveExperienceLevels(-cost);
        set(player, data.forget());
        player.level().playSound(null, player, DragonSkills.chime("page").value(), SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    private static final Identifier RESONANCE = Identifier.parse("dragon_grimoires:resonance");

    /** Those that are attributes, at least in part. */
    private static final java.util.List<Skill> GIVERS = Skill.ALL.stream().filter(s -> !s.bonuses.isEmpty()).toList();

    /** Gives and takes the attributes of the skills. Health is kept with the player, or it would be lost on every login. */
    private static void apply(ServerPlayer player) {
        for (Skill skill : GIVERS) {
            int rank = skill.rank(player);
            for (Skill.Bonus bonus : skill.bonuses)
                bonus.holder().ifPresent(a -> modify(player, a, DragonSkills.id(skill.id), skill.times(rank) * bonus.amount(), bonus.operation()));
        }
        // resonance of grimoire and wand: whatever element Dragon Grimoires is making stronger gets some more
        double more = Skill.RESONANCE.percent(player), all = Skill.ARCHMAGE.percent(player);
        for (Skill skill : new Skill[]{Skill.EMBER_STORM, Skill.FROST_TIDE, Skill.ROOT_GALE})
            for (Skill.Bonus bonus : skill.bonuses)
                bonus.holder().ifPresent(a -> {
                    AttributeInstance power = player.getAttribute(a);
                    modify(player, a, DragonSkills.id("resonance"), power != null && power.hasModifier(RESONANCE) ? more : 0, AttributeModifier.Operation.ADD_VALUE);
                    modify(player, a, DragonSkills.id("archmage"), all, AttributeModifier.Operation.ADD_VALUE);
                });
    }

    /** Gives, changes or takes away what a skill adds to an attribute. */
    public static void modify(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier old = instance.getModifier(id);
        if (amount == 0) {
            if (old != null) instance.removeModifier(id);
        } else if (old == null || old.amount() != amount) {
            AttributeModifier modifier = new AttributeModifier(id, amount, operation);
            if (attribute.is(Attributes.MAX_HEALTH)) instance.addOrReplacePermanentModifier(modifier);
            else instance.addOrUpdateTransientModifier(modifier);
        } else return;
        if (attribute.is(Attributes.MAX_HEALTH) && player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 10 == 0) apply(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.hasData(DragonSkills.DATA)) {
            player.setData(DragonSkills.DATA, SkillData.EMPTY);
            player.sendSystemMessage(Component.translatable("message." + DragonSkills.ID + ".welcome", Component.keybind("key." + DragonSkills.ID + ".open").withStyle(net.minecraft.ChatFormatting.GOLD)));
        }
        SkillData old = data(player), now = old.renewed();
        if (now != old) {
            player.setData(DragonSkills.DATA, now);
            // whoever comes back with fewer levels and an empty tree has to be told before going out
            if (now.level() != old.level()) player.sendSystemMessage(Component.translatable("message." + DragonSkills.ID + ".counted", old.level(), now.level(), now.points(), Component.keybind("key." + DragonSkills.ID + ".open").withStyle(net.minecraft.ChatFormatting.GOLD)));
        }
        apply(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        apply(player);
        if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
    }
}
