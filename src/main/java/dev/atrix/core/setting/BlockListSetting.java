/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Liste de blocs identifiée par leur identifiant de registre
 * (ex. {@code minecraft:diamond_ore}).
 *
 * <p>On stocke des <b>identifiants</b> et non des objets {@link Block} : la
 * liste reste valide même si le bloc a été retiré/modifié par un mod, et le
 * JSON reste lisible à la main.
 */
public class BlockListSetting extends Setting<java.util.List<Block>> {
    public BlockListSetting(String name, String description, List<Block> defaults) {
        super(name, description, (java.util.List<Block>) new ArrayList<>(defaults));
    }

    @SafeVarargs
    public BlockListSetting(String name, Block... defaults) {
        this(name, "", List.of(defaults));
    }

    public List<Block> getBlocks() {
        return Collections.unmodifiableList(value);
    }

    public boolean contains(Block block) {
        return value.contains(block);
    }

    public void add(Block block) {
        if (!value.contains(block)) {
            List<Block> copy = new ArrayList<>(value);
            copy.add(block);
            set(copy);
        }
    }

    public void remove(Block block) {
        if (value.contains(block)) {
            List<Block> copy = new ArrayList<>(value);
            copy.remove(block);
            set(copy);
        }
    }

    public void toggleBlock(Block block) {
        if (contains(block)) {
            remove(block);
        } else {
            add(block);
        }
    }

    @Override
    public void set(java.util.List<Block> newValue) {
        if (newValue == null) {
            return;
        }
        super.set(new ArrayList<>(newValue));
    }

    @Override
    public String displayValue() {
        return value.size() + (value.size() > 1 ? " blocs" : " bloc");
    }

    public String namesPreview() {
        if (value.isEmpty()) {
            return "aucun";
        }
        List<String> names = new ArrayList<>();
        for (Block b : value) {
            names.add(blockId(b));
            if (names.size() == 3) {
                break;
            }
        }
        String preview = String.join(", ", names);
        return value.size() > 3 ? preview + ", …" : preview;
    }

    public static String blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    @Override
    public JsonElement toJson() {
        JsonArray array = new JsonArray();
        for (Block block : value) {
            array.add(blockId(block));
        }
        return array;
    }

    @Override
    public void fromJson(JsonElement json) {
        if (!hasValue(json) || !json.isJsonArray()) {
            return;
        }
        Set<Block> parsed = new LinkedHashSet<>();
        for (JsonElement element : json.getAsJsonArray()) {
            if (!element.isJsonPrimitive()) {
                continue;
            }
            Identifier id = Identifier.tryParse(element.getAsString());
            if (id == null) {
                continue;
            }
            Block block = BuiltInRegistries.BLOCK.getValue(id);
            if (block != null && block != Blocks.AIR) {
                parsed.add(block);
            }
        }
        setSilently(new ArrayList<>(parsed));
    }
}
