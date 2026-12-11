package github.rensir.ironstaff;

import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

@GameTestHolder(StaffExpansion.ID)
@PrefixGameTestTemplate(false)
public final class StaffGameTests {
    @GameTest(template = "empty")
    public static void repeatPrechecksMatchNativeCreativeAndSurvivalRules(GameTestHelper test) {
        var player = player(test);
        var spell = SpellRegistry.getSpell("irons_spellbooks:firebolt");
        var magic = MagicData.getPlayerMagicData(player);
        var manaSetting = io.redspace.ironsspellbooks.config.ServerConfigs.CREATIVE_MANA_COST;
        var cooldownSetting = io.redspace.ironsspellbooks.config.ServerConfigs.CREATIVE_COOLDOWN;
        boolean oldMana = manaSetting.get();
        boolean oldCooldown = cooldownSetting.get();
        try {
            for (boolean creative : new boolean[]{false, true}) {
                player.setGameMode(creative ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL);
                for (boolean chargeMana : new boolean[]{false, true}) {
                    for (boolean respectCooldown : new boolean[]{false, true}) {
                        manaSetting.set(chargeMana);
                        cooldownSetting.set(respectCooldown);
                        for (boolean cooling : new boolean[]{false, true}) {
                            magic.getPlayerCooldowns().clearCooldowns();
                            if (cooling) magic.getPlayerCooldowns().addCooldown(spell, 100);
                            for (int mana : new int[]{0, 1000}) {
                                magic.setMana(mana);
                                boolean nativeResult = spell.canBeCastedBy(1, CastSource.SPELLBOOK, magic, player).isSuccess();
                                boolean requestResult = StaffRepeatChecks.ready(player, spell, 1, magic.getMana(), cooling, false);
                                test.assertTrue(requestResult == nativeResult, "Repeat precheck diverged from native creative/survival rules");
                            }
                        }
                    }
                }
            }
        } finally {
            manaSetting.set(oldMana);
            cooldownSetting.set(oldCooldown);
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void repeatedUseCannotDoubleChargeOrSkipCooldown(GameTestHelper test) {
        var player = player(test);
        var staff = item("graybeard_staff");
        StaffStorage.setScroll(staff, scroll());
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        var magic = MagicData.getPlayerMagicData(player);
        magic.setMana(1000);
        float initial = magic.getMana();
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
        test.assertTrue(magic.isCasting(), "First use did not start");
        int level = magic.getCastingSpellLevel();
        var spell = SpellRegistry.getSpell("irons_spellbooks:firebolt");
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
        test.assertTrue(magic.isCasting() && magic.getMana() == initial, "Duplicate use interrupted or charged the active cast");
        spell.castSpell(test.getLevel(), level, player, CastSource.SPELLBOOK, true);
        magic.resetCastingState();
        float afterFirst = magic.getMana();
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
        test.assertTrue(!magic.isCasting() && magic.getMana() == afterFirst, "Repeated use skipped cooldown or charged a failed cast");
        magic.getPlayerCooldowns().clearCooldowns();
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
        test.assertTrue(magic.isCasting(), "Second use could not start after cooldown ended");
        spell.castSpell(test.getLevel(), magic.getCastingSpellLevel(), player, CastSource.SPELLBOOK, true);
        test.assertTrue(magic.getMana() == initial - 2 * spell.getManaCost(level)
                && StaffStorage.getScroll(staff).getCount() == 1, "Two completed casts did not charge exactly twice and preserve the scroll");
        magic.resetCastingState();
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void heldHudAlwaysPrefersTheFirstLoadedHand(GameTestHelper test) {
        ItemStack loaded = item("graybeard_staff");
        StaffStorage.setScroll(loaded, scroll());
        var focus = new ItemStack(Items.AMETHYST_SHARD);
        var mainIron = HeldSpellSelection.choose(loaded, new ItemStack(Items.STICK),
                hand -> hand == InteractionHand.OFF_HAND ? focus : ItemStack.EMPTY);
        test.assertTrue(mainIron != null && mainIron.isIron() && mainIron.hand() == InteractionHand.MAIN_HAND,
                "Offhand Goety focus overrode the mainhand staff");
        var mainGoety = HeldSpellSelection.choose(new ItemStack(Items.STICK), loaded,
                hand -> hand == InteractionHand.MAIN_HAND ? focus : ItemStack.EMPTY);
        test.assertTrue(mainGoety != null && !mainGoety.isIron() && mainGoety.hand() == InteractionHand.MAIN_HAND,
                "Offhand staff overrode the mainhand Goety focus");
        var fallback = HeldSpellSelection.choose(item("graybeard_staff"), loaded, hand -> ItemStack.EMPTY);
        test.assertTrue(fallback != null && fallback.isIron() && fallback.hand() == InteractionHand.OFF_HAND,
                "An empty mainhand staff blocked the loaded offhand staff");
        var both = HeldSpellSelection.choose(loaded, loaded.copy(), hand -> ItemStack.EMPTY);
        test.assertTrue(both != null && both.hand() == InteractionHand.MAIN_HAND, "Two loaded staffs ignored mainhand priority");
        var goetyFallback = HeldSpellSelection.choose(ItemStack.EMPTY, new ItemStack(Items.STICK),
                hand -> hand == InteractionHand.OFF_HAND ? focus : ItemStack.EMPTY);
        test.assertTrue(goetyFallback != null && !goetyFallback.isIron(), "Offhand focus fallback failed");
        test.assertTrue(HeldSpellSelection.choose(ItemStack.EMPTY, ItemStack.EMPTY, hand -> ItemStack.EMPTY) == null,
                "Empty hands produced a HUD selection");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void staffScrollNeverJoinsTheSpellWheel(GameTestHelper test) {
        var player = player(test);
        var staff = item("graybeard_staff");
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        int before = new io.redspace.ironsspellbooks.api.magic.SpellSelectionManager(player).getSpellCount();
        StaffStorage.setScroll(staff, scroll());
        var manager = new io.redspace.ironsspellbooks.api.magic.SpellSelectionManager(player);
        test.assertTrue(manager.getSpellCount() == before && !ISpellContainer.isSpellContainer(staff),
                "The staff's private slot leaked into the native spell wheel");
        test.succeed();
    }

    private static ItemStack item(String id) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.parse("irons_spellbooks:" + id)));
    }

    private static ItemStack scroll() {
        ItemStack scroll = item("scroll");
        ISpellContainer.createScrollContainer(SpellRegistry.getSpell("irons_spellbooks:firebolt"), 1, scroll);
        return scroll;
    }

    private static FakePlayer player(GameTestHelper test) {
        return new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "StaffTest"));
    }

    @GameTest(template = "empty")
    public static void allNativeStavesStartEmpty(GameTestHelper test) {
        int count = 0;
        for (var item : ForgeRegistries.ITEMS.getValues()) {
            ItemStack staff = new ItemStack(item);
            if (StaffStorage.isStaff(staff)) {
                test.assertTrue(StaffStorage.getScroll(staff).isEmpty(), "A newly created staff contained a scroll");
                test.assertTrue(!staff.hasTag(), "Reading an empty staff created persistent data");
                count++;
            }
        }
        test.assertTrue(count >= 6, "Native staff recognition missed registered staves");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void scrollSurvivesSaveAndIsIndependent(GameTestHelper test) {
        ItemStack staff = item("graybeard_staff");
        ItemStack input = scroll();
        StaffStorage.setScroll(staff, input);
        input.shrink(1);
        ItemStack restored = ItemStack.of(staff.save(new CompoundTag()));
        test.assertTrue(StaffStorage.getScroll(restored).getCount() == 1, "Saved staff lost its scroll");
        test.assertTrue(StaffStorage.getSpell(restored).getSpell() == SpellRegistry.getSpell("irons_spellbooks:firebolt"), "Spell data was lost");
        test.assertTrue(StaffStorage.getScroll(item("graybeard_staff")).isEmpty(), "Two staffs shared one slot");
        StaffStorage.setScroll(restored, ItemStack.EMPTY);
        test.assertTrue(StaffStorage.getScroll(restored).isEmpty() && !StaffStorage.getScroll(staff).isEmpty(), "Clearing a copy changed another staff");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void shiftClickAndNormalPickupConserveScroll(GameTestHelper test) {
        var player = player(test);
        player.getInventory().setItem(0, item("graybeard_staff"));
        player.getInventory().setItem(9, scroll());
        var menu = new StaffMenu(1, player.getInventory(), 0);
        test.assertTrue(menu.getSlot(0).getMaxStackSize() == 1 && !menu.getSlot(0).mayPlace(new ItemStack(Items.STONE)), "Invalid slot rules");
        menu.quickMoveStack(player, 1);
        test.assertTrue(player.getInventory().getItem(9).isEmpty() && StaffStorage.getScroll(player.getMainHandItem()).getCount() == 1, "Insertion failed to transfer exactly one scroll");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        test.assertTrue(menu.getCarried().getCount() == 1 && StaffStorage.getScroll(player.getMainHandItem()).isEmpty(), "Pickup duplicated or lost the scroll");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        menu.quickMoveStack(player, 0);
        test.assertTrue(StaffStorage.getScroll(player.getMainHandItem()).isEmpty(), "Shift removal left a duplicate in NBT");
        int count = 0;
        for (int index = 0; index < 36; index++) if (StaffStorage.isScroll(player.getInventory().getItem(index))) count += player.getInventory().getItem(index).getCount();
        test.assertTrue(count == 1, "Scroll count was not conserved");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void staffCannotBeMovedThroughMenu(GameTestHelper test) {
        var player = player(test);
        ItemStack staff = item("graybeard_staff");
        player.getInventory().setItem(0, staff);
        player.getInventory().setItem(9, new ItemStack(Items.STONE));
        var menu = new StaffMenu(1, player.getInventory(), 0);
        menu.clicked(28, 0, ClickType.PICKUP, player);
        menu.clicked(28, 0, ClickType.THROW, player);
        menu.clicked(1, 0, ClickType.SWAP, player);
        menu.quickMoveStack(player, 28);
        test.assertTrue(player.getMainHandItem() == staff && menu.getCarried().isEmpty(), "The bound staff moved");
        player.getInventory().setItem(0, item("graybeard_staff"));
        test.assertTrue(!menu.stillValid(player), "Replacing the bound stack did not invalidate the menu");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void offhandStaffRejectsSwapAndAcceptsScroll(GameTestHelper test) {
        var player = player(test);
        ItemStack staff = item("graybeard_staff");
        player.setItemInHand(InteractionHand.OFF_HAND, staff);
        player.getInventory().setItem(9, scroll());
        var menu = new StaffMenu(1, player.getInventory(), 40);
        menu.clicked(1, 40, ClickType.SWAP, player);
        test.assertTrue(player.getOffhandItem() == staff, "Offhand swap moved the bound staff");
        menu.quickMoveStack(player, 1);
        test.assertTrue(!StaffStorage.getScroll(staff).isEmpty(), "Offhand staff did not store the scroll");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void emptyStaffLeavesNativeUseUntouched(GameTestHelper test) {
        var player = player(test);
        player.setItemInHand(InteractionHand.MAIN_HAND, item("graybeard_staff"));
        var event = new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND);
        StaffCasting.onRightClick(event);
        test.assertTrue(!event.isCanceled(), "An empty staff intercepted native spellbook behavior");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void nativeCastUsesManaCooldownAndKeepsScroll(GameTestHelper test) {
        var player = player(test);
        player.moveTo(test.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1)), 0, 0);
        var staff = item("graybeard_staff");
        StaffStorage.setScroll(staff, scroll());
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        var magic = MagicData.getPlayerMagicData(player);
        magic.setMana(1000);
        float initialMana = magic.getMana();
        var event = new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND);
        MinecraftForge.EVENT_BUS.post(event);
        var spell = SpellRegistry.getSpell("irons_spellbooks:firebolt");
        test.assertTrue(event.isCanceled() && magic.isCasting() && magic.getCastingSpellId().equals(spell.getSpellId()), "A staff with no spellbook failed to choose its scroll");
        test.assertTrue(magic.getCastSource() == CastSource.SPELLBOOK && magic.getPlayerCastingItem() == staff, "Native casting received the wrong source or item");
        int level = magic.getCastingSpellLevel();
        spell.castSpell(test.getLevel(), level, player, magic.getCastSource(), true);
        test.assertTrue(magic.getMana() == initialMana - spell.getManaCost(level), "Native mana was not charged");
        test.assertTrue(magic.getPlayerCooldowns().isOnCooldown(spell), "Native cooldown was not applied");
        test.assertTrue(StaffStorage.getScroll(staff).getCount() == 1, "Casting consumed the installed scroll");
        magic.resetCastingState();
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void insufficientManaBlocksStaffAndNativeAttributesApply(GameTestHelper test) {
        var player = player(test);
        var staff = item("graybeard_staff");
        StaffStorage.setScroll(staff, scroll());
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        var magic = MagicData.getPlayerMagicData(player);
        magic.setMana(0);
        var event = new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND);
        MinecraftForge.EVENT_BUS.post(event);
        test.assertTrue(event.isCanceled() && !magic.isCasting(), "Insufficient mana still started a spell");
        var spell = SpellRegistry.getSpell("irons_spellbooks:firebolt");
        var cooldown = player.getAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.COOLDOWN_REDUCTION.get());
        double previous = cooldown.getBaseValue();
        int base = MagicManager.getEffectiveSpellCooldown(spell, player, CastSource.SPELLBOOK);
        cooldown.setBaseValue(previous + .5);
        test.assertTrue(MagicManager.getEffectiveSpellCooldown(spell, player, CastSource.SPELLBOOK) < base, "Player cooldown reduction did not affect the native route");
        test.assertTrue(StaffStorage.getScroll(staff).getCount() == 1, "Failed casting consumed the scroll");
        test.succeed();
    }
}
