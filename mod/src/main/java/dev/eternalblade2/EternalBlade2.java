package dev.eternalblade2;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * The Eternal Blade 2: the companion mod for the modpack of the same name. See DESIGN.md at the repo's root.
 */
@Mod(EternalBlade2.MODID)
public final class EternalBlade2 {
    public static final String MODID = "eternalblade2";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EternalBlade2(IEventBus modBus, ModContainer container) {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
