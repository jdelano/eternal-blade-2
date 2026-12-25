package dev.eternalblade2.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import dev.eternalblade2.EternalBlade2;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

/**
 * A Super Factory Manager disk holding a program and its labels, built from data, so the companion mod doesn't compile
 * against SFM: {@code sfm:program} is the program's text, {@code sfm:labels} maps each label to the blocks it names.
 * Fire can't burn it. Empty if SFM isn't loaded or the data no longer reads.
 */
public final class SfmDisk {
    private SfmDisk() {}

    public static ItemStack of(HolderLookup.Provider registries, String program, Map<String, List<BlockPos>> labels) {
        if (!BuiltInRegistries.ITEM.containsKey(Identifier.parse("sfm:disk"))) return ItemStack.EMPTY;
        JsonObject positions = new JsonObject();
        labels.forEach((label, blocks) -> {
            JsonArray list = new JsonArray();
            for (BlockPos pos : blocks) {
                JsonArray xyz = new JsonArray();
                xyz.add(pos.getX());
                xyz.add(pos.getY());
                xyz.add(pos.getZ());
                list.add(xyz);
            }
            positions.add(label, list);
        });
        JsonObject labelHolder = new JsonObject();
        labelHolder.add("labels", positions);
        JsonObject components = new JsonObject();
        components.addProperty("sfm:program", program);
        components.add("sfm:labels", labelHolder);
        // Fire can't take it: the Crucible Lord may well fall in its crucible.
        JsonObject resistant = new JsonObject();
        resistant.addProperty("types", "#minecraft:is_fire");
        components.add("minecraft:damage_resistant", resistant);
        JsonObject stack = new JsonObject();
        stack.addProperty("id", "sfm:disk");
        stack.addProperty("count", 1);
        stack.add("components", components);
        return ItemStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registries), stack)
                .resultOrPartial(error -> EternalBlade2.LOGGER.warn("Couldn't make the Crucible's program disk: {}", error))
                .orElse(ItemStack.EMPTY);
    }
}
