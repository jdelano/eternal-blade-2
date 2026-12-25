package dev.eternalblade2.registry;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.RemakerMenu;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, EternalBlade2.MODID);

    /** The Drowned Foundry's Remaker (fold/RemakerMenu). */
    public static final Supplier<MenuType<RemakerMenu>> REMAKER = MENUS.register("remaker",
            () -> new MenuType<>(RemakerMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {}
}
