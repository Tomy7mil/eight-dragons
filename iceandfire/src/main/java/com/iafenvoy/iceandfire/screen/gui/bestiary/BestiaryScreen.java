package com.iafenvoy.iceandfire.screen.gui.bestiary;

import net.minecraft.client.gui.GuiPipeline;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.BestiaryPage;
import com.iafenvoy.iceandfire.data.SeaSerpentType;
import com.iafenvoy.iceandfire.data.TrollType;
import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.item.component.BestiaryPageComponent;
import com.iafenvoy.iceandfire.registry.*;
import com.iafenvoy.iceandfire.registry.tag.IafItemTags;
import com.iafenvoy.iceandfire.screen.menu.BestiaryMenu;
import com.iafenvoy.iceandfire.util.ItemRandomizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

public class BestiaryScreen extends AbstractContainerScreen<BestiaryMenu> {
    /** How long a line may be. */
    private static final float LINE = 183;
    protected static final int X = 390;
    protected static final int Y = 245;
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/bestiary.png");
    private static final Identifier DRAWINGS_0 = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/drawings_0.png");
    private static final Identifier DRAWINGS_1 = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/drawings_1.png");
    private static volatile int resourceGeneration;
    private int cachedGeneration = -1;
    private final Map<Identifier, ParsedPage> pageCache = new HashMap<>();

    /** where a picture of an item is, in pixels of the book; or a place that opens another chapter */
    private record Spot(float x, float y, float width, float height, @Nullable ItemStack[] stacks, @Nullable String chapter) {
        boolean at(double px, double py) {
            return px >= this.x && py >= this.y && px < this.x + this.width && py < this.y + this.height;
        }
    }

    private record ParsedPage(List<Consumer<GuiGraphicsExtractor>> drawings, List<String> text, List<Spot> spots) { }

    /** what stands beside the name of each chapter in the index; several take turns */
    private static final Map<String, String> ICONS = Map.ofEntries(
            Map.entry("introduction", "manuscript"), Map.entry("dragoneggs", "dragonegg_red,dragonegg_blue,dragonegg_electric,dragonegg_turquoise,dragonegg_verdant,dragonegg_terracotta,dragonegg_zephyr,dragonegg_midnight"),
            Map.entry("firedragon", "dragon_skull_fire"), Map.entry("icedragon", "dragon_skull_ice"), Map.entry("lightningdragon", "dragon_skull_lightning"), Map.entry("waterdragon", "dragon_skull_water"),
            Map.entry("plantdragon", "dragon_skull_plant"), Map.entry("earthdragon", "dragon_skull_earth"), Map.entry("winddragon", "dragon_skull_wind"), Map.entry("arcanedragon", "dragon_skull_arcane"),
            Map.entry("firedragonegg", "dragonegg_red"), Map.entry("icedragonegg", "dragonegg_blue"), Map.entry("lightningdragonegg", "dragonegg_electric"), Map.entry("waterdragonegg", "dragonegg_turquoise"),
            Map.entry("plantdragonegg", "dragonegg_verdant"), Map.entry("earthdragonegg", "dragonegg_terracotta"), Map.entry("winddragonegg", "dragonegg_zephyr"), Map.entry("arcanedragonegg", "dragonegg_midnight"),
            Map.entry("tameddragons", "dragon_stick"), Map.entry("materials", "dragonbone"), Map.entry("elements", "fire_dragon_blood,ice_dragon_blood,lightning_dragon_blood,water_dragon_blood,plant_dragon_blood,earth_dragon_blood,wind_dragon_blood,arcane_dragon_blood"),
            Map.entry("mausoleums", "dread_key"), Map.entry("alchemy", "fire_dragon_blood"), Map.entry("dragonforge", "dragonsteel_fire_ingot"), Map.entry("hippogryph", "hippogryph_egg"), Map.entry("gorgon", "gorgon_head"),
            Map.entry("pixie", "pixie_dust"), Map.entry("cyclops", "cyclops_eye"), Map.entry("siren", "siren_tear"), Map.entry("hippocampus", "hippocampus_fin"), Map.entry("deathworm", "deathworm_egg"),
            Map.entry("cockatrice", "rotten_egg"), Map.entry("stymphalianbird", "stymphalian_bird_feather"), Map.entry("troll", "troll_tusk"), Map.entry("amphithere", "amphithere_feather"), Map.entry("seaserpent", "sea_serpent_fang"),
            Map.entry("dread_mobs", "dread_shard"), Map.entry("ghost", "ectoplasm"));

    public static void invalidatePageCache() {
        resourceGeneration++;
    }

    private ParsedPage currentPage() {
        if (this.cachedGeneration != resourceGeneration) {
            this.pageCache.clear();
            this.cachedGeneration = resourceGeneration;
        }
        String fileName = this.pageType.name() + "_" + this.bookPages + ".txt";
        String language = Minecraft.getInstance().options.languageCode.toLowerCase(Locale.ROOT);
        Identifier location = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "lang/bestiary/" + language + "_0/" + fileName);
        return this.pageCache.computeIfAbsent(location, key -> this.loadPage(key, fileName));
    }

    private ParsedPage loadPage(Identifier location, String fileName) {
        var manager = Minecraft.getInstance().getResourceManager();
        Optional<Resource> resource = manager.getResource(location);
        // every kind of Spanish reads the pages in Spanish
        if (resource.isEmpty() && location.getPath().startsWith("lang/bestiary/es_")) resource = manager.getResource(Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "lang/bestiary/es_es_0/" + fileName));
        if (resource.isEmpty()) resource = manager.getResource(Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "lang/bestiary/en_us_0/" + fileName));
        List<Consumer<GuiGraphicsExtractor>> drawings = new ArrayList<>();
        List<String> text = new ArrayList<>();
        List<Spot> spots = new ArrayList<>();
        if (resource.isEmpty()) {
            IceAndFire.LOGGER.warn("Missing bestiary page {}", location);
            return new ParsedPage(List.of(), List.of(), List.of());
        }
        try (var reader = resource.get().openAsReader()) {
            int blockDepth = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.contains("<") && !line.contains(">")) {
                    text.add(line);
                    continue;
                }
                try {
                    if (line.startsWith("<image>")) {
                        String[] fields = line.substring(8, line.length() - 1).trim().split("\\s+");
                        Identifier texture = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/gui/bestiary/" + fields[0]);
                        int x = Integer.parseInt(fields[1]), y = Integer.parseInt(fields[2]);
                        int u = Integer.parseInt(fields[3]), v = Integer.parseInt(fields[4]);
                        int width = Integer.parseInt(fields[5]), height = Integer.parseInt(fields[6]);
                        float scale = Float.parseFloat(fields[7]) * 512F;
                        drawings.add(ms -> this.drawImage(ms, texture, x, y, u, v, width, height, scale));
                    } else if (line.startsWith("<item>") || line.startsWith("<block>")) {
                        boolean block = line.startsWith("<block>");
                        String[] fields = line.substring(block ? 8 : 7, line.length() - 1).trim().split("\\s+");
                        ItemStack[] stacks = stacks(fields[0]);
                        int x = Integer.parseInt(fields[2]), y = Integer.parseInt(fields[3]);
                        float scale = Float.parseFloat(fields[4]) * 2F;
                        int depth = block ? ++blockDepth : 0;
                        drawings.add(ms -> {
                            if (block) this.drawBlockStack(ms, turn(stacks), x, y, scale, depth);
                            else this.drawItemStack(ms, turn(stacks), x, y, scale);
                        });
                        spots.add(new Spot(x * scale, y * scale, 16 * scale, 16 * scale, stacks, null));
                    } else if (line.startsWith("<text>")) {
                        // words where one wants them, in pixels of the book: x, y, size, colour, and where x is in them (0 left, 0.5 middle, 1 right)
                        String[] fields = line.substring(7, line.length() - 1).trim().split("\\s+", 6);
                        float x = Float.parseFloat(fields[0]), y = Float.parseFloat(fields[1]), scale = Float.parseFloat(fields[2]), at = Float.parseFloat(fields[4]);
                        int color = 0xFF000000 | Integer.parseInt(fields[3], 16);
                        drawings.add(ms -> this.drawWords(ms, fields[5], x, y, scale, color, at));
                    } else if (line.startsWith("<link>")) {
                        String[] fields = line.substring(7, line.length() - 1).trim().split("\\s+");
                        spots.add(new Spot(Float.parseFloat(fields[0]), Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3]), null, fields[4]));
                    } else if (line.startsWith("<recipe>")) {
                        String[] fields = line.substring(9, line.length() - 1).trim().split("\\s+");
                        float scale = Float.parseFloat(fields[fields.length - 1]);
                        int x = Integer.parseInt(fields[fields.length - 3]), y = Integer.parseInt(fields[fields.length - 2]);
                        ItemStack result = new ItemStack(getItemByRegistryName(fields[0]));
                        ItemStack[] ingredients = new ItemStack[9];
                        Arrays.fill(ingredients, ItemStack.EMPTY);
                        int slot = 8;
                        for (int i = fields.length - 5; i >= 2; i -= 2)
                            ingredients[slot--] = new ItemStack(getItemByRegistryName(fields[i]));
                        drawings.add(ms -> { this.drawRecipe(ms, result, ingredients, x, y, scale); });
                    }
                } catch (RuntimeException exception) {
                    IceAndFire.LOGGER.warn("Invalid bestiary directive in {}: {}", location, line, exception);
                }
            }
        } catch (IOException exception) {
            IceAndFire.LOGGER.error("Could not read bestiary page {}", location, exception);
        }
        return new ParsedPage(List.copyOf(drawings), List.copyOf(text), List.copyOf(spots));
    }

    /** One item, or several with commas between them that take turns. */
    private static ItemStack[] stacks(String names) {
        ItemStack[] stacks = Arrays.stream(names.split(",")).map(name -> new ItemStack(getItemByRegistryName(name))).filter(stack -> !stack.isEmpty()).toArray(ItemStack[]::new);
        return stacks.length == 0 ? new ItemStack[]{ItemStack.EMPTY} : stacks;
    }

    private static ItemStack turn(ItemStack[] stacks) {
        LocalPlayer player = Minecraft.getInstance().player;
        return stacks[player == null ? 0 : player.tickCount / 25 % stacks.length];
    }

    /** The same thing of every element that there is, one after another, {@code later} seconds behind; %s is the element. */
    private static ItemStack everyElement(String name, int later) {
        ItemStack[] all = Arrays.stream(DragonElement.values()).filter(DragonElement::exists).map(e -> new ItemStack(getItemByRegistryName("iceandfire:" + special(name, e)))).filter(stack -> !stack.isEmpty()).toArray(ItemStack[]::new);
        LocalPlayer player = Minecraft.getInstance().player;
        return all.length == 0 ? ItemStack.EMPTY : all[((player == null ? 0 : player.tickCount / 25) + later) % all.length];
    }

    private static String special(String name, DragonElement element) {
        if (name.equals("lily")) return switch (element) {
            case ICE -> "frost_lily";
            case WATER -> "tide_lily";
            case PLANT -> "bramble_lily";
            case EARTH -> "stone_lily";
            case WIND -> "breeze_lily";
            case ARCANE -> "star_lily";
            default -> element.id() + "_lily";
        };
        return name.equals("%s_stew") && element == DragonElement.ICE ? "frost_stew" : String.format(name, element.id());
    }

    private void drawWords(GuiGraphicsExtractor ms, String words, float x, float y, float scale, int color, float at) {
        String s = withKeys(words);
        ms.pose().pushMatrix();
        ms.pose().translate(x - this.font.width(s) * scale * at, y);
        ms.pose().scale(scale, scale);
        ms.text(this.font, s, 0, 0, color, false);
        ms.pose().popMatrix();
    }

    /** {key.something} is what somebody has to press for it today. */
    private static String withKeys(String s) {
        for (int i; (i = s.indexOf("{key.")) >= 0 && s.indexOf('}', i) > 0; ) s = s.substring(0, i) + Component.keybind(s.substring(i + 1, s.indexOf('}', i))).getString() + s.substring(s.indexOf('}', i) + 1);
        return s;
    }

    /** what the index shows: the chapters that can be read, and those of dragons that are still to be found, beside their eggs */
    public final List<BestiaryPage> allPageTypes = new ArrayList<>();
    private final Set<BestiaryPage> readable = new HashSet<>();
    public final List<IndexPageButton> indexButtons = new ArrayList<>();
    protected final ItemStack book;
    public BestiaryPage pageType;
    public ChangePageButton previousPage;
    public ChangePageButton nextPage;
    public int bookPages;
    public int indexPages;
    public int indexPagesTotal = 1;
    protected boolean index;

    public BestiaryScreen(BestiaryMenu container, Inventory inv, Component name) {
        super(container, inv, name, X, Y);
        this.book = container.getBook();
        if (!this.book.isEmpty() && this.book.getItem() == IafItems.BESTIARY.get())
            if (this.book.has(IafDataComponents.BESTIARY_PAGES.get())) {
                BestiaryPageComponent component = this.book.get(IafDataComponents.BESTIARY_PAGES.get());
                if (component == null) component = new BestiaryPageComponent(List.of());
                this.readable.addAll(BestiaryPage.readable(component.pages()));
                for (BestiaryPage page : IafRegistries.BESTIARY_PAGE)
                    if (this.readable.contains(page) || this.readable.stream().anyMatch(egg -> egg.name().equals(page.name() + "egg"))) this.allPageTypes.add(page);
                this.allPageTypes.sort(Comparator.comparingInt(IafRegistries.BESTIARY_PAGE::getId));
                this.indexPagesTotal = (int) Math.ceil(this.allPageTypes.size() / 10D);
            }
        this.index = true;
    }

    private static Item getItemByRegistryName(String registryName) {
        Identifier id = Identifier.tryParse(registryName);
        return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id).map(Holder.Reference::value).orElse(Items.AIR);
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();
        this.indexButtons.clear();
        int centerX = this.leftPos;
        int centerY = this.topPos;
        this.previousPage = new ChangePageButton(centerX + 15, centerY + 215, false, 0, (p_214132_1_) -> {
            if ((this.index ? this.indexPages > 0 : this.pageType != null)) {
                if (this.index) {
                    this.indexPages--;
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(IafSounds.BESTIARY_PAGE, 1.0F, 0.25F));
                } else if (this.bookPages > 0) {
                    this.bookPages--;
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(IafSounds.BESTIARY_PAGE, 1.0F, 0.25F));
                } else this.index = true;
            }
        });
        this.addRenderableWidget(this.previousPage);
        this.nextPage = new ChangePageButton(centerX + 357, centerY + 215, true, 0, (p_214132_1_) -> {
            if (this.index ? this.indexPages < this.indexPagesTotal - 1 : this.pageType != null && this.bookPages < this.pageType.pageCount()) {
                if (this.index) this.indexPages++;
                else this.bookPages++;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(IafSounds.BESTIARY_PAGE, 1.0F, 0.25F));
            }
        });
        this.addRenderableWidget(this.nextPage);
        if (!this.allPageTypes.isEmpty()) {
            for (int i = 0; i < this.allPageTypes.size(); i++) {
                //noinspection ExtractMethodRecommender
                int xIndex = i % -2;
                int yIndex = i % 10;
                int id = 2 + i;
                BestiaryPage chapter = this.allPageTypes.get(i);
                String[] icons = ICONS.getOrDefault(chapter.name(), "manuscript").split(",");
                for (int k = 0; k < icons.length; k++) icons[k] = IceAndFire.MOD_ID + ":" + icons[k];
                ItemStack[] icon = stacks(String.join(",", icons));
                IndexPageButton button = new IndexPageButton(centerX + 15 + (xIndex * 200), centerY + 10 + (yIndex * 20) - (xIndex == 1 ? 20 : 0), Component.translatable("bestiary." + chapter.name().toLowerCase(Locale.ROOT)), widget -> {
                    if (this.indexButtons.get(id - 2) != null) this.open(this.allPageTypes.get(id - 2));
                }, () -> turn(icon), this.readable.contains(chapter));
                this.indexButtons.add(button);
                this.addRenderableWidget(button);
            }
        }
    }

    private void open(BestiaryPage chapter) {
        if (!this.readable.contains(chapter)) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(IafSounds.BESTIARY_PAGE, 1.0F, 0.25F));
        this.index = false;
        this.bookPages = 0;
        this.pageType = chapter;
    }

    @Nullable
    private BestiaryPage chapter(@Nullable String name) {
        return this.readable.stream().filter(page -> page.name().equals(name)).findFirst().orElse(null);
    }

    @Override
    public boolean mouseClicked(@NotNull MouseButtonEvent event, boolean doubleClick) {
        // before the window itself, which takes every click for its own
        if (!this.index && this.pageType != null) for (Spot spot : this.currentPage().spots()) {
            BestiaryPage chapter = this.chapter(spot.chapter);
            if (chapter == null || !spot.at(event.x() - this.leftPos, event.y() - this.topPos)) continue;
            this.open(chapter);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** The wheel turns the pages. */
    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY == 0) return super.mouseScrolled(x, y, scrollX, scrollY);
        ChangePageButton button = scrollY < 0 ? this.nextPage : this.previousPage;
        // back from the first page of a chapter to the index only on purpose, with the arrow
        if (scrollY < 0 || this.index || this.bookPages > 0) button.onPress(null);
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractBackground(context);
        context.blit(GuiPipeline.TEXTURED, TEXTURE, this.leftPos, this.topPos, 0, 0, X, Y, 390, 390);
    }

    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float partialTicks = context.partialTicks();
        for (Renderable widget : this.renderables)
            if (widget instanceof IndexPageButton button) {
                button.active = this.index;
                button.setVisible(this.index);
            }
        for (int i = 0; i < this.indexButtons.size(); i++)
            this.indexButtons.get(i).active = i < 10 * (this.indexPages + 1) && i >= 10 * (this.indexPages) && this.index;
        super.extractRenderState(context);
        int cornerX = this.leftPos;
        int cornerY = this.topPos;
        context.pose().pushMatrix();
        context.pose().translate(cornerX, cornerY);
        if (!this.index) {
            this.drawPerPage(context, this.bookPages);
            int pageLeft = this.bookPages * 2 + 1;
            int pageRight = pageLeft + 1;
            context.text(this.font, String.valueOf(pageLeft), X / 4, Y - 32, 0xFF303030, false);
            context.text(this.font, String.valueOf(pageRight), X * 3 / 4, Y - 32, 0xFF303030, false);
            this.point(context, mouseX, mouseY);
        }
        context.pose().popMatrix();
    }

    /** The name of what the mouse is on, and a thin line around what can be clicked. */
    private void point(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        double x = mouseX - this.leftPos, y = mouseY - this.topPos;
        for (Spot spot : this.currentPage().spots()) {
            if (!spot.at(x, y)) continue;
            if (spot.stacks != null) {
                ItemStack stack = turn(spot.stacks);
                if (!stack.isEmpty()) context.setTooltipForNextFrame(this.font, stack.getHoverName(), mouseX, mouseY);
            } else if (this.chapter(spot.chapter) != null) {
                int x0 = (int) spot.x, y0 = (int) spot.y, x1 = (int) (spot.x + spot.width), y1 = (int) (spot.y + spot.height), ink = 0x907A5A32;
                context.fill(x0, y0, x1, y0 + 1, ink);
                context.fill(x0, y1 - 1, x1, y1, ink);
                context.fill(x0, y0 + 1, x0 + 1, y1 - 1, ink);
                context.fill(x1 - 1, y0 + 1, x1, y1 - 1, ink);
            }
        }
    }

    public void drawPerPage(GuiGraphicsExtractor ms, int bookPages) {
        this.imageFromTxt(ms);
        LocalPlayer player = Minecraft.getInstance().player;
        assert player != null;
        if (this.pageType.equals(IafBestiaryPages.INTRODUCTION)) {
            if (bookPages == 1) {
                this.drawItemStack(ms, new ItemStack(IafBlocks.SAPPHIRE_ORE.get()), 30, 20, 2.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.SAPPHIRE_GEM.get()), 40, 55, 2F);
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 0, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                boolean drawGold = player.tickCount % 20 < 10;
                this.drawItemStack(ms, new ItemStack(drawGold ? Items.GOLD_NUGGET : IafItems.SILVER_NUGGET.get()), 144, 34, 1.5F);
                this.drawItemStack(ms, new ItemStack(drawGold ? Items.GOLD_NUGGET : IafItems.SILVER_NUGGET.get()), 161, 34, 1.5F);
                this.drawItemStack(ms, new ItemStack(drawGold ? IafBlocks.GOLD_PILE.get() : IafBlocks.SILVER_PILE.get()), 151, 7, 2F);
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 90, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(Blocks.OAK_PLANKS), 161, 124, 1.5F);
                this.drawItemStack(ms, new ItemStack(Blocks.OAK_PLANKS), 161, 107, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.MANUSCRIPT.get()), 161, 91, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafBlocks.LECTERN.get()), 151, 78, 2F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.TAMED_DRAGONS)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 90, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(Items.BONE), 145, 124, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.PORKCHOP), 145, 107, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BONE), 145, 91, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.PORKCHOP), 161, 124, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BONE), 161, 107, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.PORKCHOP), 161, 91, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BONE), 177, 124, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.PORKCHOP), 177, 107, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BONE), 177, 91, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_MEAL.get()), 151, 78, 2F);
            }
            if (bookPages == 1) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 0, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_SKULL_FIRE.get()), 161, 17, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.STICK), 161, 32, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.STICK), 161, 47, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_STAFF.get()), 151, 10, 2F);
            }
            if (bookPages == 2) {
                ms.pose().pushMatrix();
                this.drawItemStack(ms, everyElement("lily", 0), 5, 14, 3.75F);
                this.drawItemStack(ms, everyElement("lily", 1), 17, 14, 3.75F);
                this.drawItemStack(ms, everyElement("lily", 2), 30, 14, 3.75F);
                ms.pose().popMatrix();
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 0, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                ItemStack stew = everyElement("%s_stew", 0);
                this.drawItemStack(ms, everyElement("lily", 0), 161, 17, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.BOWL), 161, 32, 1.5F);
                this.drawItemStack(ms, new ItemStack(stew.is(IafItems.FIRE_STEW.get()) ? Items.BLAZE_ROD : stew.is(IafItems.FROST_STEW.get()) ? Items.PRISMARINE_CRYSTALS : Items.CHORUS_FRUIT), 177, 17, 1.5F);
                this.drawItemStack(ms, stew, 151, 10, 2F);

                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 65, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();

                this.drawItemStack(ms, new ItemStack(Items.STICK), 144, 97, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 180, 110, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 180, 92, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 198, 92, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 198, 74, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_HORN.get()), 151, 60, 2F);

            }
            if (bookPages == 3) {
                int j = 18;
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONARMOR_IRON_HEAD.get(), 1), j += 16, 60, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONARMOR_IRON_NECK.get(), 1), j += 16, 60, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONARMOR_IRON_BODY.get(), 1), j += 16, 60, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONARMOR_IRON_TAIL.get(), 1), j + 16, 60, 1.5F);

                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 10, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 160, 12, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 180, 31, 1.35f);
                this.drawItemStack(ms, new ItemStack(Items.IRON_INGOT), 199, 50, 1.35f);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_FLUTE.get()), 151, 18, 2F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.MATERIALS)) {
            if (bookPages == 0) {
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONSCALES_RED.get()), 18, 16, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BONE.get()), 70, 10, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.WITHERBONE.get()), 130, 68, 2.5F);

                int j = 18;
                this.drawItemStack(ms, new ItemStack(IafDragonColors.RED.helmet.get()), j += 16, 110, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafDragonColors.RED.chestplate.get()), j += 16, 110, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafDragonColors.RED.leggings.get()), j += 16, 110, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafDragonColors.RED.boots.get()), j + 16, 110, 1.5F);
            }
            if (bookPages == 1) {
                int j = 1;
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_SWORD.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_PICKAXE.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_AXE.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_SHOVEL.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_HOE.get()), j += 16, 14, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_BOW.get()), j + 16, 14, 1.5F);

                this.drawItemStack(ms, new ItemStack(IafItems.FIRE_DRAGON_FLESH.get()), 18, 24, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.FIRE_DRAGON_HEART.get()), 70, 14, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGON_SKULL_FIRE.get()), 70, 39, 3.75F);
            }
            if (bookPages == 2)
                this.drawItemStack(ms, new ItemStack(IafItems.FIRE_DRAGON_BLOOD.get()), 18, 23, 3.75F);
        } else if (this.pageType.equals(IafBestiaryPages.ALCHEMY)) {
            if (bookPages == 0) {
                for (int i = 0; i < 3; i++) this.drawItemStack(ms, everyElement("%s_dragon_blood", i), 2 + 16 * i, 24, 3.75F);
                this.drawItemStack(ms, new ItemStack(IafItems.DRAGONBONE_SWORD.get()), 161, 17, 1.5F);
                this.drawItemStack(ms, everyElement("%s_dragon_blood", 0), 161, 32, 1.5F);
                this.drawItemStack(ms, everyElement("dragonbone_sword_%s", 0), 151, 10, 2F);
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 0, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
            }
        } else if (this.pageType.equals(IafBestiaryPages.HIPPOGRYPH)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(0.8F, 0.8F);
                this.drawImage(ms, DRAWINGS_0, 29, 150, 303, 151, 61, 36, 512F);
                this.drawImage(ms, DRAWINGS_0, 91, 150, 364, 151, 61, 36, 512F);
                this.drawImage(ms, DRAWINGS_0, 151, 150, 425, 151, 61, 36, 512F);
                this.drawImage(ms, DRAWINGS_0, 29, 190, 303, 187, 61, 36, 512F);
                this.drawImage(ms, DRAWINGS_0, 91, 190, 364, 187, 61, 36, 512F);
                this.drawImage(ms, DRAWINGS_0, 151, 190, 425, 187, 61, 36, 512F);
                this.drawImage(ms, DRAWINGS_0, 90, 230, 425, 223, 61, 35, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(ItemRandomizer.random(IafItemTags.TAME_HIPPOGRYPH)), 70, 20, 3.75F);
            }
            if (bookPages == 1) {
                this.drawItemStack(ms, new ItemStack(Items.STICK), 16, 24, 3.75F);

                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 10, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(Items.FEATHER), 160, 31, 1.35F);
                int drawType = player.tickCount % 60 > 40 ? 2 : player.tickCount % 60 > 20 ? 1 : 0;
                this.drawItemStack(ms, new ItemStack(drawType == 0 ? Items.IRON_HORSE_ARMOR : drawType == 1 ? Items.GOLDEN_HORSE_ARMOR : Items.DIAMOND_HORSE_ARMOR), 180, 31, 1.35F);
                this.drawItemStack(ms, new ItemStack(Items.FEATHER), 199, 31, 1.35F);
                this.drawItemStack(ms, new ItemStack(drawType == 0 ? IafItems.IRON_HIPPOGRYPH_ARMOR.get() : drawType == 1 ? IafItems.GOLD_HIPPOGRYPH_ARMOR.get() : IafItems.DIAMOND_HIPPOGRYPH_ARMOR.get()), 151, 18, 2F);
                this.drawItemStack(ms, new ItemStack(ItemRandomizer.random(IafItemTags.BREED_HIPPOGRYPH)), 70, 23, 3.75F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.GORGON)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 10, 89, 473, 117, 19, 34, 512F);
                this.drawImage(ms, DRAWINGS_0, 50, 78, 399, 106, 28, 45, 512F);
                this.drawImage(ms, DRAWINGS_0, 100, 89, 455, 117, 18, 34, 512F);
                ms.pose().popMatrix();

                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 70, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();

                this.drawItemStack(ms, new ItemStack(Items.STRING), 160, 97, 1.35F);
                this.drawItemStack(ms, new ItemStack(Items.LEATHER), 180, 97, 1.35F);
                this.drawItemStack(ms, new ItemStack(Items.STRING), 199, 97, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.BLINDFOLD.get()), 171, 65, 2F);
            }
            if (bookPages == 1) {
                this.drawItemStack(ms, new ItemStack(IafItems.GORGON_HEAD.get()), 16, 12, 3.75F);
                ms.pose().pushMatrix();
                ms.pose().scale(1.7F, 1.7F);
                this.drawImage(ms, DRAWINGS_0, 37, 95, 473, 117, 19, 34, 512F);
                this.drawImage(ms, DRAWINGS_0, 60, 95, 455, 117, 18, 34, 512F);
                ms.pose().popMatrix();
            }
        } else if (this.pageType.equals(IafBestiaryPages.PIXIE)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                this.drawImage(ms, DRAWINGS_0, 20, 60, 371, 258, 47, 35, 512F);
                this.drawImage(ms, DRAWINGS_0, 42, 95, 416, 258, 45, 35, 512F);
                this.drawImage(ms, DRAWINGS_0, 67, 60, 462, 258, 47, 35, 512F);
                this.drawImage(ms, DRAWINGS_0, 88, 95, 370, 293, 47, 35, 512F);
                this.drawImage(ms, DRAWINGS_0, 110, 60, 416, 293, 47, 35, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(IafItems.PIXIE_DUST.get()), 70, 10, 3.75F);
                ms.pose().pushMatrix();
                ms.pose().scale(0.9F, 0.9F);
                ms.pose().translate(20, 24);
                ms.pose().pushMatrix();
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 150, 100, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(Blocks.GLASS), 160, 113, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.GLASS), 199, 113, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.OAK_PLANKS), 180, 113, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.GLASS), 160, 131, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.GLASS), 199, 131, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.GLASS), 180, 150, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.GLASS), 160, 150, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.GLASS), 199, 150, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafBlocks.JAR_EMPTY.get()), 171, 85, 2F);
                ms.pose().popMatrix();
                ms.pose().popMatrix();

            }
            if (bookPages == 1) {
                this.drawItemStack(ms, new ItemStack(IafItems.AMBROSIA.get()), 14, 22, 3.75F);
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 100, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();

                this.drawItemStack(ms, new ItemStack(IafItems.PIXIE_DUST.get()), 180, 131, 1.35F);
                this.drawItemStack(ms, new ItemStack(Items.BOWL), 180, 150, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.AMBROSIA.get()), 171, 85, 2F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.CYCLOPS)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 185, 8, 399, 328, 24, 63, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 1) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 50, 35, 423, 328, 24, 63, 512F);
                //drawImage(ms, DRAWINGS_0, 68, 60, 447, 328, 24, 63, 512F);
                ms.pose().popMatrix();

                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 50, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();

                this.drawItemStack(ms, new ItemStack(Items.LEATHER_HELMET), 180, 76, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 160, 76, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 199, 76, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 160, 57, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 180, 57, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 199, 57, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.SHEEP_HELMET.get()), 165, 45, 2F);

                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 144, 95, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(Items.LEATHER_CHESTPLATE), 180, 126, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 160, 126, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 199, 126, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 160, 107, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 199, 107, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 160, 145, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 180, 145, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 199, 145, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.SHEEP_CHESTPLATE.get()), 165, 95, 2F);
            }
            if (bookPages == 2) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 185, 30, 447, 328, 24, 63, 512F);
                ms.pose().popMatrix();

                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 13, 24, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(Items.LEATHER_LEGGINGS), 34, 46, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 14, 46, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 53, 46, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 14, 27, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 34, 27, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 53, 27, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 14, 65, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 53, 65, 1.35F);

                this.drawItemStack(ms, new ItemStack(IafItems.SHEEP_LEGGINGS.get()), 64, 27, 2F);
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 13, 84, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(Items.LEATHER_BOOTS), 34, 94, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 14, 113, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 53, 113, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 14, 94, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.WOOL.white()), 53, 94, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.SHEEP_BOOTS.get()), 64, 73, 2F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.SIREN)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.25F, 1.25F);
                this.drawImage(ms, DRAWINGS_1, 190, 25, 0, 0, 25, 42, 512F);
                this.drawImage(ms, DRAWINGS_1, 220, 15, 25, 0, 25, 42, 512F);
                this.drawImage(ms, DRAWINGS_1, 255, 25, 50, 0, 25, 42, 512F);

                this.drawImage(ms, DRAWINGS_1, 190, 135, 0, 42, 26, 28, 512F);
                this.drawImage(ms, DRAWINGS_1, 220, 125, 26, 42, 26, 28, 512F);
                this.drawImage(ms, DRAWINGS_1, 255, 135, 52, 42, 26, 28, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 1) {
                this.drawItemStack(ms, new ItemStack(IafItems.EARPLUGS.get()), 18, 40, 3.75F);

                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 160, 0, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();


                this.drawItemStack(ms, new ItemStack(Blocks.OAK_BUTTON), 180, 20, 1.35F);
                this.drawItemStack(ms, new ItemStack(Blocks.OAK_BUTTON), 215, 20, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.EARPLUGS.get()), 170, 10, 2F);
                this.drawItemStack(ms, new ItemStack(IafItems.SHINY_SCALES.get()), 123, 75, 2.25F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.HIPPOCAMPUS)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                this.drawImage(ms, DRAWINGS_1, 210, 25, 0, 70, 57, 49, 512F);
                this.drawImage(ms, DRAWINGS_1, 265, 25, 57, 70, 57, 49, 512F);
                this.drawImage(ms, DRAWINGS_1, 320, 25, 0, 119, 57, 49, 512F);
                this.drawImage(ms, DRAWINGS_1, 210, 80, 57, 119, 57, 49, 512F);
                this.drawImage(ms, DRAWINGS_1, 265, 80, 0, 168, 57, 49, 512F);
                this.drawImage(ms, DRAWINGS_1, 320, 80, 57, 168, 57, 49, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 1) {
                this.drawItemStack(ms, new ItemStack(ItemRandomizer.random(IafItemTags.TEMPT_HIPPOCAMPUS)), 37, 33, 2.25F);
                this.drawItemStack(ms, new ItemStack(Items.PRISMARINE_CRYSTALS), 37, 73, 2.25F);
            }
            if (bookPages == 2) {
                this.drawItemStack(ms, new ItemStack(Items.STICK), 35, 25, 2.25F);
                this.drawItemStack(ms, new ItemStack(IafItems.SHINY_SCALES.get()), 35, 75, 2.25F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.DEATHWORM)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                this.drawImage(ms, DRAWINGS_1, 230, 25, 0, 217, 133, 16, 512F);
                this.drawImage(ms, DRAWINGS_1, 230, 50, 0, 233, 133, 16, 512F);
                this.drawImage(ms, DRAWINGS_1, 230, 75, 0, 249, 133, 16, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 1) {
                ms.pose().pushMatrix();
                this.drawImage(ms, DRAWINGS_1, 25, 95, 0, 265, 148, 44, 512F);
                this.drawImage(ms, DRAWINGS_1, 250, 5, 0, 309, 81, 162, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 2) {
                int drawType = player.tickCount % 60 > 40 ? 2 : player.tickCount % 60 > 20 ? 1 : 0;
                Item chitin = switch (drawType) {
                    case 2 -> IafItems.DEATH_WORM_CHITIN_RED.get();
                    case 1 -> IafItems.DEATH_WORM_CHITIN_WHITE.get();
                    default -> IafItems.DEATH_WORM_CHITIN_YELLOW.get();
                };
                this.drawItemStack(ms, new ItemStack(chitin, 1), 17, 30, 3.75F);
                this.drawItemStack(ms, new ItemStack(drawType == 2 ? IafItems.DEATHWORM_RED_HELMET.get() : drawType == 1 ? IafItems.DEATHWORM_WHITE_HELMET.get() : IafItems.DEATHWORM_YELLOW_HELMET.get()), 92, 8, 2.25F);
                this.drawItemStack(ms, new ItemStack(drawType == 2 ? IafItems.DEATHWORM_RED_CHESTPLATE.get() : drawType == 1 ? IafItems.DEATHWORM_WHITE_CHESTPLATE.get() : IafItems.DEATHWORM_YELLOW_CHESTPLATE.get()), 112, 8, 2.25F);
                this.drawItemStack(ms, new ItemStack(drawType == 2 ? IafItems.DEATHWORM_RED_LEGGINGS.get() : drawType == 1 ? IafItems.DEATHWORM_WHITE_LEGGINGS.get() : IafItems.DEATHWORM_YELLOW_LEGGINGS.get()), 132, 8, 2.25F);
                this.drawItemStack(ms, new ItemStack(drawType == 2 ? IafItems.DEATHWORM_RED_BOOTS.get() : drawType == 1 ? IafItems.DEATHWORM_WHITE_BOOTS.get() : IafItems.DEATHWORM_YELLOW_BOOTS.get()), 152, 8, 2.25F);
                this.drawItemStack(ms, new ItemStack(IafItems.DEATHWORM_EGG.get()), 125, 42, 2.25F);
            }
            if (bookPages == 3) {
                this.drawItemStack(ms, new ItemStack(IafItems.DEATHWORM_EGG_GIGANTIC.get(), 1), 125, 4, 2.25F);
                this.drawItemStack(ms, new ItemStack(Items.FISHING_ROD), 115, 55, 2.25F);
                this.drawItemStack(ms, new ItemStack(Items.FISHING_ROD), 135, 55, 2.25F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.COCKATRICE)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_1, 155, 10, 114, 0, 88, 36, 512F);
                this.drawImage(ms, DRAWINGS_1, 155, 45, 114, 36, 88, 36, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 1) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 18, 10, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();

                this.drawItemStack(ms, new ItemStack(Items.STRING), 20, 30, 1.35F);
                this.drawItemStack(ms, new ItemStack(Items.LEATHER), 40, 30, 1.35F);
                this.drawItemStack(ms, new ItemStack(Items.STRING), 59, 30, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.BLINDFOLD.get()), 60, 18, 2F);
                this.drawItemStack(ms, new ItemStack(IafItems.WITHERBONE.get()), 30, 58, 2.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.ROTTEN_EGG.get()), 109, 18, 2.5F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.STYMPHALIAN_BIRD)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_1, 34, 46, 114, 72, 59, 37, 512F);
                this.drawImage(ms, DRAWINGS_1, 155, 35, 114, 109, 67, 35, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(IafItems.STYMPHALIAN_BIRD_FEATHER.get()), 109, 60, 2.5F);
            }
            if (bookPages == 1) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 18, 10, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();

                this.drawItemStack(ms, new ItemStack(Items.FLINT), 40, 13, 1.35F);
                this.drawItemStack(ms, new ItemStack(Items.STICK), 40, 30, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.STYMPHALIAN_BIRD_FEATHER.get()), 40, 49, 1.35F);
                this.drawItemStack(ms, new ItemStack(IafItems.STYMPHALIAN_ARROW.get()), 60, 18, 2F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.TROLL)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_1, 15, 60, 156, 211, 25, 58, 512F);
                this.drawImage(ms, DRAWINGS_1, 50, 55, 181, 211, 25, 58, 512F);
                this.drawImage(ms, DRAWINGS_1, 85, 60, 206, 211, 25, 58, 512F);
                this.drawImage(ms, DRAWINGS_1, 155, 22, 114, 145, 24, 66, 512F);
                this.drawImage(ms, DRAWINGS_1, 190, 19, 188, 142, 47, 69, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 1) {
                int i = (player.tickCount % (TrollType.BuiltinWeapon.values().length * 20)) / 20;
                this.drawItemStack(ms, new ItemStack(TrollType.BuiltinWeapon.values()[i].getItem()), 30, 7, 2.5F);
                int j = (player.tickCount % (TrollType.values().size() * 20)) / 20;
                this.drawItemStack(ms, new ItemStack(TrollType.values().get(j).leather.get()), 100, 30, 2.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.TROLL_TUSK.get()), 120, 30, 2.5F);
            }
            if (bookPages == 2) {
                int j = (player.tickCount % (TrollType.values().size() * 20)) / 20;
                this.drawItemStack(ms, new ItemStack(TrollType.values().get(j).helmet.get()), 27, 15, 1.5F);
                this.drawItemStack(ms, new ItemStack(TrollType.values().get(j).chestplate.get()), 47, 15, 1.5F);
                this.drawItemStack(ms, new ItemStack(TrollType.values().get(j).leggings.get()), 67, 15, 1.5F);
                this.drawItemStack(ms, new ItemStack(TrollType.values().get(j).boots.get()), 87, 15, 1.5F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.AMPHITHERE)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(0.75F, 0.75F);
                this.drawImage(ms, DRAWINGS_1, 70, 97, 257, 163, 136, 93, 512F);
                this.drawImage(ms, DRAWINGS_1, 270, 50, 148, 267, 120, 51, 512F);
                this.drawImage(ms, DRAWINGS_1, 380, 50, 148, 318, 120, 51, 512F);
                this.drawImage(ms, DRAWINGS_1, 270, 100, 148, 369, 120, 51, 512F);
                this.drawImage(ms, DRAWINGS_1, 380, 100, 148, 420, 120, 51, 512F);
                this.drawImage(ms, DRAWINGS_1, 330, 150, 268, 267, 120, 51, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 2) {
                this.drawItemStack(ms, new ItemStack(IafItems.AMPHITHERE_FEATHER.get()), 30, 20, 2.5F);
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 19, 71, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                this.drawItemStack(ms, new ItemStack(Items.FLINT), 36, 73, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.STICK), 36, 89, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.AMPHITHERE_FEATHER.get()), 36, 106, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.AMPHITHERE_ARROW.get()), 60, 65, 2F);
            }
        } else if (this.pageType.equals(IafBestiaryPages.SEA_SERPENT)) {
            if (bookPages == 0) {
                ms.pose().pushMatrix();
                ms.pose().scale(0.75F, 0.75F);
                this.drawImage(ms, DRAWINGS_1, 290, 5, 422, 0, 90, 64, 512F);
                this.drawImage(ms, DRAWINGS_1, 380, 5, 422, 64, 90, 64, 512F);
                this.drawImage(ms, DRAWINGS_1, 290, 70, 422, 128, 90, 64, 512F);
                this.drawImage(ms, DRAWINGS_1, 380, 70, 422, 192, 90, 64, 512F);
                this.drawImage(ms, DRAWINGS_1, 290, 140, 422, 256, 90, 64, 512F);
                this.drawImage(ms, DRAWINGS_1, 380, 140, 422, 320, 90, 64, 512F);
                this.drawImage(ms, DRAWINGS_1, 345, 210, 422, 384, 90, 64, 512F);
                ms.pose().popMatrix();
            }
            if (bookPages == 1) {
                this.drawImage(ms, DRAWINGS_1, 60, 90, 337, 0, 70, 83, 512F);
                int j = (player.tickCount % (SeaSerpentType.values().size() * 20)) / 20;
                this.drawItemStack(ms, new ItemStack(SeaSerpentType.values().get(j).scale.get()), 130, 40, 2.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.SERPENT_FANG.get()), 90, 40, 2.5F);
            }
            if (bookPages == 2) {
                ms.pose().pushMatrix();
                ms.pose().scale(1.5F, 1.5F);
                this.drawImage(ms, DRAWINGS_0, 19, 31, 389, 1, 50, 48, 512F);
                ms.pose().popMatrix();
                int j = (player.tickCount % (SeaSerpentType.values().size() * 20)) / 20;
                this.drawItemStack(ms, new ItemStack(IafItems.SERPENT_FANG.get()), 36, 32, 1.5F);
                this.drawItemStack(ms, new ItemStack(Items.STICK), 36, 48, 1.5F);
                this.drawItemStack(ms, new ItemStack(SeaSerpentType.values().get(j).scale.get()), 36, 66, 1.5F);
                this.drawItemStack(ms, new ItemStack(SeaSerpentType.values().get(j).helmet.get()), 34, 125, 1.5F);
                this.drawItemStack(ms, new ItemStack(SeaSerpentType.values().get(j).chestplate.get()), 50, 125, 1.5F);
                this.drawItemStack(ms, new ItemStack(SeaSerpentType.values().get(j).leggings.get()), 66, 125, 1.5F);
                this.drawItemStack(ms, new ItemStack(SeaSerpentType.values().get(j).boots.get()), 82, 125, 1.5F);
                this.drawItemStack(ms, new ItemStack(IafItems.SEA_SERPENT_ARROW.get()), 60, 33, 2F);
            }
        }
        this.writeFromTxt(ms);
    }

    public void imageFromTxt(GuiGraphicsExtractor ms) {
        for (var drawing : this.currentPage().drawings()) drawing.accept(ms);
    }

    private void drawRecipe(GuiGraphicsExtractor ms, ItemStack result, ItemStack[] ingredients, int x, int y, float scale) {
        ms.pose().pushMatrix();
        ms.pose().translate(x, y);
        ms.pose().scale(scale, scale);
        ms.pose().popMatrix();
        for (int i = 0; i < 9; i++) {
            ms.pose().pushMatrix();
            ms.pose().translate(44, 20);
            ms.pose().translate(x + i % 3 * 22 * scale, (float) (y + Math.floor((double) i / 3) * 22 * scale));
            ms.item(ingredients[i], 0, 0);
            ms.pose().popMatrix();
        }
        ms.pose().pushMatrix();
        ms.pose().translate(40, 20);
        float finScale = scale * 1.5F;
        ms.pose().translate((x + 70.0F * finScale), (y + 10.0F * finScale));
        ms.pose().scale(finScale, finScale);
        ms.item(result, 0, 0);
        ms.pose().popMatrix();

        ms.pose().pushMatrix();
        ms.pose().translate(x, y);
        ms.pose().scale(scale, scale);
        ms.pose().translate(37F, 13);
        ms.pose().scale(1.5F, 1.5F);
        this.drawImage(ms, DRAWINGS_0, 0, 0, 389, 1, 50, 48, 512F);
        ms.pose().popMatrix();
    }

    public void writeFromTxt(GuiGraphicsExtractor ms) {
        int linenumber = 0;
        for (String line : this.currentPage().text()) {
            ms.pose().pushMatrix();
            if (this.usingVanillaFont()) {
                ms.pose().scale(0.945F, 0.945F);
                ms.pose().translate(0, 5.5F);
            }
            line = withKeys(line);
            boolean left = linenumber <= 19;
            ms.pose().translate(left ? 15 : 220, left ? 20 + linenumber * 10 : (linenumber - 19) * 10);
            // a line that is too long for its page is written a bit closer, instead of running into the fold or off the paper
            ms.pose().scale(Math.min(1, LINE / Math.max(1, this.font.width(line))), 1);
            ms.text(this.font, line, 0, 0, 0xFF303030, false);
            linenumber++;
            ms.pose().popMatrix();
        }
        ms.pose().pushMatrix();
        String s = I18n.get("bestiary." + this.pageType.name());
        // as large as the page allows: long names used to run over the fold
        float scale = Math.min(2, 166F / this.font.width(s));
        ms.pose().scale(scale, scale);
        ms.text(this.font, s, 10, 2, 0xFF7A756A, false);
        ms.pose().popMatrix();
    }

    private boolean usingVanillaFont() {
        return this.font == Minecraft.getInstance().font;
    }

    public void drawImage(GuiGraphicsExtractor ms, Identifier texture, int x, int y, int u, int v, int width, int height, float scale) {
        ms.pose().pushMatrix();
        ms.pose().scale(scale / 512F, scale / 512F);
        ms.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, 512, 512);
        ms.pose().popMatrix();
    }

    private void drawItemStack(GuiGraphicsExtractor ms, ItemStack stack, int x, int y, float scale) {
        ms.pose().pushMatrix();
        ms.pose().scale(scale, scale);
        ms.item(stack, x, y);
        ms.pose().popMatrix();
    }

    private void drawBlockStack(GuiGraphicsExtractor ms, ItemStack stack, int x, int y, float scale, int zScale) {
        ms.pose().pushMatrix();
        ms.pose().scale(scale, scale);
        ms.pose().translate(0, 0);
        ms.item(stack, x, y);
        ms.pose().popMatrix();
    }

    @Override
    protected void extractLabels(@NotNull GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        //Remove texts.
    }
}
