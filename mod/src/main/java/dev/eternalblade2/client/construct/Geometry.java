package dev.eternalblade2.client.construct;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Reads a creature's model from assets/eternalblade2/geometry/&lt;name&gt;.json, written by tools/gen/construct_art.py
 * along with its texture: its texture size, and its parts, each listed after its parent, with a pivot, a rotation in
 * degrees and cubes ({@code uv}, {@code origin}, {@code size}, {@code inflate}).
 */
final class Geometry {
    private Geometry() {}

    static LayerDefinition load(String name) {
        return load(name, 0.0F);
    }

    /** The model with every cube grown by {@code inflate} more pixels on each side, for a shell round it. */
    static LayerDefinition load(String name, float inflate) {
        String path = "/assets/eternalblade2/geometry/" + name + ".json";
        try (InputStream in = Geometry.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing model " + path);
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            MeshDefinition mesh = new MeshDefinition();
            Map<String, PartDefinition> parts = new HashMap<>();
            for (JsonElement element : json.getAsJsonArray("parts")) {
                JsonObject part = element.getAsJsonObject();
                CubeListBuilder cubes = CubeListBuilder.create();
                for (JsonElement c : part.getAsJsonArray("cubes")) {
                    JsonObject cube = c.getAsJsonObject();
                    float[] uv = floats(cube, "uv"), origin = floats(cube, "origin"), size = floats(cube, "size");
                    cubes.texOffs((int) uv[0], (int) uv[1]).addBox(origin[0], origin[1], origin[2], size[0], size[1], size[2],
                            new CubeDeformation(cube.get("inflate").getAsFloat() + inflate));
                }
                float[] pivot = floats(part, "pivot"), rotation = floats(part, "rotation");
                PartPose pose = PartPose.offsetAndRotation(pivot[0], pivot[1], pivot[2],
                        rotation[0] * Mth.DEG_TO_RAD, rotation[1] * Mth.DEG_TO_RAD, rotation[2] * Mth.DEG_TO_RAD);
                JsonElement parent = part.get("parent");
                PartDefinition into = parent == null || parent.isJsonNull() ? mesh.getRoot() : parts.get(parent.getAsString());
                String partName = part.get("name").getAsString();
                parts.put(partName, into.addOrReplaceChild(partName, cubes, pose));
            }
            JsonArray texture = json.getAsJsonArray("texture");
            return LayerDefinition.create(mesh, texture.get(0).getAsInt(), texture.get(1).getAsInt());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static float[] floats(JsonObject json, String key) {
        JsonArray array = json.getAsJsonArray(key);
        float[] values = new float[array.size()];
        for (int i = 0; i < values.length; i++) values[i] = array.get(i).getAsFloat();
        return values;
    }
}
