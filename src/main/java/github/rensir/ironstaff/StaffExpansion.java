package github.rensir.ironstaff;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(StaffExpansion.ID)
public final class StaffExpansion {
    public static final String ID = "iron_staff_expansion";
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);
    public static final RegistryObject<MenuType<StaffMenu>> STAFF_MENU = MENUS.register("staff", () -> IForgeMenuType.create(StaffMenu::new));

    public StaffExpansion(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        MENUS.register(bus);
        StaffNetwork.register();
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGH, StaffCasting::onRightClick);
    }

    public static ResourceLocation location(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
