package dragondeep.block;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.noise.Noise;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.List;

/** Plays a tune of three notes, then one of four and one of five; whoever plays all of them back is given what the organ has kept, and so is everybody who listened. */
public class OrganCoreBlockEntity extends BlockEntity {
    private static final int ROUNDS = 3, BEAT = 14, PATIENCE = 400;
    /** rounds won, notes of the tune that have been played back, ticks of the tune that is playing (-1 when it is the turn of the player) */
    private int round, at, playing = -1, waits, rest;
    private boolean won, on;

    public OrganCoreBlockEntity(BlockPos pos, BlockState state) {
        super(Content.ORGAN_ENTITY.get(), pos, state);
    }

    /** Always the same tune for the same organ, and another one for each round. */
    private int note(int i) {
        long h = this.worldPosition.asLong() * 0x9E3779B97F4A7C15L ^ (this.round * 31L + i) * 0x632BE59BD9B4E019L;
        h = (h ^ h >>> 29) * 0xBF58476D1CE4E5B9L;
        int n = (int) Math.floorMod(h ^ h >>> 31, 5L);
        return i > 0 && n == this.raw(i - 1) ? (n + 2) % 5 : n;
    }

    private int raw(int i) {
        long h = this.worldPosition.asLong() * 0x9E3779B97F4A7C15L ^ (this.round * 31L + i) * 0x632BE59BD9B4E019L;
        h = (h ^ h >>> 29) * 0xBF58476D1CE4E5B9L;
        return (int) Math.floorMod(h ^ h >>> 31, 5L);
    }

    private int length() {
        return 3 + this.round;
    }

    void begin(ServerLevel level, ServerPlayer player) {
        if (this.won) {
            player.sendOverlayMessage(Component.translatable("message.dragon_deep.organ.sung"));
            this.play();
            return;
        }
        this.on = true;
        player.sendOverlayMessage(Component.translatable("message.dragon_deep.organ.listen", this.round + 1, ROUNDS).withStyle(ChatFormatting.LIGHT_PURPLE));
        this.play();
    }

    private void play() {
        if (this.playing >= 0) return;
        this.playing = 0;
        this.at = this.rest = 0;
    }

    void tick(ServerLevel level) {
        if (this.playing >= 0) {
            int t = this.playing++, i = t / BEAT - 1;
            if (t % BEAT == 0 && i >= 0 && i < this.length()) this.key(level, this.note(i));
            if (i >= this.length()) {
                this.playing = -1;
                this.waits = PATIENCE;
                if (!this.won) this.tell(level, Component.translatable("message.dragon_deep.organ.turn").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            return;
        }
        if (this.rest > 0) {
            if (--this.rest == 0) this.play();
        } else if (this.on && this.waits > 0 && --this.waits == 0) this.on = false;
    }

    private void key(ServerLevel level, int note) {
        for (BlockPos q : BlockPos.betweenClosed(this.worldPosition.offset(-8, -1, -9), this.worldPosition.offset(8, 3, 9))) {
            BlockState s = level.getBlockState(q);
            if (s.getBlock() instanceof OrganCrystalBlock && s.getValue(OrganCrystalBlock.NOTE) == note) OrganCrystalBlock.sound(level, q.immutable(), s, BEAT - 3);
        }
    }

    void played(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (this.playing >= 0) return;
        OrganCrystalBlock.sound(level, pos, state, 8);
        // whoever plays on before the organ has begun again is not judged for it
        if (!this.on || this.won || this.rest > 0) return;
        this.waits = PATIENCE;
        if (state.getValue(OrganCrystalBlock.NOTE) != this.note(this.at)) {
            this.at = 0;
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2, 0.5F);
            this.tell(level, Component.translatable("message.dragon_deep.organ.wrong").withStyle(ChatFormatting.RED));
            if (DragonDeep.here(level)) Noise.make(player, Vec3.atCenterOf(pos), 22);
            this.rest = 24;
            return;
        }
        if (++this.at < this.length()) return;
        this.at = 0;
        this.round++;
        this.setChanged();
        level.playSound(null, this.worldPosition, Content.CALM_BELL_RING.get(), SoundSource.BLOCKS, 2, 1.2F + this.round * 0.1F);
        if (this.round < ROUNDS) {
            this.tell(level, Component.translatable("message.dragon_deep.organ.right", this.round + 1, ROUNDS).withStyle(ChatFormatting.LIGHT_PURPLE));
            this.rest = 34;
        } else this.win(level);
    }

    private void win(ServerLevel level) {
        this.won = true;
        this.on = false;
        this.round = ROUNDS - 1;
        this.setChanged();
        Vec3 at = Vec3.atBottomCenterOf(this.worldPosition.above());
        Payloads.fx(level, FxKind.PILLAR, Theme.VOID, at, 2, 34);
        Payloads.fx(level, FxKind.SHOCKWAVE, Theme.VOID, at, 16, 30);
        ExperienceOrb.award(level, at, 160);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, DragonDeep.id("chests/organ")));
        List<ServerPlayer> there = this.near(level);
        for (ServerPlayer p : there) {
            table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).withOptionalParameter(LootContextParams.THIS_ENTITY, p).withLuck(p.getLuck()).create(LootContextParamSets.CHEST), stack -> {
                ItemEntity item = new ItemEntity(level, at.x, at.y + 0.3, at.z, stack);
                item.setDeltaMovement((level.getRandom().nextDouble() - 0.5) * 0.3, 0.35, (level.getRandom().nextDouble() - 0.5) * 0.3);
                item.setUnlimitedLifetime();
                if (there.size() > 1) item.setTarget(p.getUUID());
                level.addFreshEntity(item);
            });
            p.sendOverlayMessage(Component.translatable("message.dragon_deep.organ.won").withStyle(ChatFormatting.LIGHT_PURPLE));
            dragonheroes.Chronicle.learn(p, "echo.organ");
            dragondeep.Learnt.deed(p, "organ");
            dragonheroes.Gestas.did(p, "echo_organ", 1);
        }
    }

    private List<ServerPlayer> near(ServerLevel level) {
        return level.getPlayers(p -> !p.isSpectator() && p.blockPosition().closerThan(this.worldPosition, 24));
    }

    private void tell(ServerLevel level, Component text) {
        this.near(level).forEach(p -> p.sendOverlayMessage(text));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("round", this.round);
        output.putBoolean("won", this.won);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.round = input.getIntOr("round", 0);
        this.won = input.getBooleanOr("won", false);
    }
}
