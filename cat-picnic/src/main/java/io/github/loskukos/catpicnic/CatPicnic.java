package io.github.loskukos.catpicnic;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CatPicnic.ID)
public final class CatPicnic {
    public static final String ID = "catpicnic";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final DeferredBlock<PicnicBlocks.Blanket> BLANKET = block("picnic_blanket", PicnicBlocks.Blanket::new, SoundType.WOOL);
    public static final DeferredBlock<PicnicBlocks.Basket> BASKET = block("picnic_basket", PicnicBlocks.Basket::new, SoundType.WOOD);
    public static final DeferredBlock<PicnicBlocks.Lantern> LANTERN = BLOCKS.registerBlock("picnic_lantern", PicnicBlocks.Lantern::new,
            p -> p.strength(0.3F).sound(SoundType.LANTERN).noOcclusion().lightLevel(s -> s.getValue(PicnicBlocks.Lantern.LIT) ? 14 : 0));
    public static final DeferredBlock<CatBlocks.Bed> BED = block("cat_bed", CatBlocks.Bed::new, SoundType.WOOL);
    public static final DeferredBlock<CatBlocks.Bowl> BOWL = block("food_bowl", CatBlocks.Bowl::new, SoundType.DECORATED_POT);
    public static final DeferredBlock<CatBlocks.Box> BOX = block("cardboard_box", CatBlocks.Box::new, SoundType.WOOD);
    public static final DeferredBlock<CatBlocks.ScratchingPost> POST = block("scratching_post", CatBlocks.ScratchingPost::new, SoundType.WOOL);
    public static final DeferredBlock<CatBlocks.CatTree> TREE = block("cat_tree", CatBlocks.CatTree::new, SoundType.WOOL);

    static {
        for (DeferredBlock<?> b : List.of(BLANKET, BASKET, LANTERN, BED, BOWL, BOX, POST, TREE)) {
            ITEMS.registerSimpleBlockItem(b);
        }
    }

    public static final DeferredItem<PicnicItems.Bell> BELL = ITEMS.registerItem("cat_bell", PicnicItems.Bell::new, p -> p.stacksTo(1));
    public static final DeferredItem<PicnicItems.Yarn> YARN = ITEMS.registerItem("yarn_ball", PicnicItems.Yarn::new, p -> p.stacksTo(16));
    public static final DeferredItem<PicnicItems.Diary> DIARY = ITEMS.registerItem("cat_diary", PicnicItems.Diary::new, p -> p.stacksTo(1));

    public static final List<String> BOWS = List.of("bow_pink", "bow_red", "bow_blue");
    public static final List<String> HATS = List.of("hat_straw", "hat_beanie", "hat_crown");

    static {
        for (String id : BOWS) ITEMS.registerItem(id, Item::new, p -> p.stacksTo(1));
        for (String id : HATS) ITEMS.registerItem(id, Item::new, p -> p.stacksTo(1));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT = ENTITIES.registerEntityType("seat", SeatEntity::new,
            MobCategory.MISC, b -> b.sized(0.2F, 0.01F).noLootTable().noSave().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<YarnEntity>> YARN_ENTITY = ENTITIES.registerEntityType("yarn_ball", YarnEntity::new,
            MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(10));

    public static final Supplier<BlockEntityType<PicnicBlocks.BasketEntity>> BASKET_ENTITY = BLOCK_ENTITIES.register("picnic_basket",
            () -> new BlockEntityType<>(PicnicBlocks.BasketEntity::new, BASKET.get()));

    static {
        TABS.register("tab", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + ID))
                .icon(() -> BLANKET.toStack())
                .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get())))
                .build());
    }

    private static <B extends Block> DeferredBlock<B> block(String name, java.util.function.Function<net.minecraft.world.level.block.state.BlockBehaviour.Properties, B> factory, SoundType sound) {
        return BLOCKS.registerBlock(name, factory, p -> p.strength(0.3F).sound(sound).noOcclusion());
    }

    public CatPicnic(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        BLOCK_ENTITIES.register(bus);
        TABS.register(bus);
        CatData.ATTACHMENTS.register(bus);
        NeoForge.EVENT_BUS.register(CatEvents.class);
    }
}
