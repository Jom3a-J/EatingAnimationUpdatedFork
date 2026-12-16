package ru.tpsd.eatinganimationmod;

import com.mojang.serialization.MapCodec;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class EatingAnimationClientMod implements ClientModInitializer {

    public static final String MOD_ID = "eatinganimationid";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        // Frames are picked in assets/<namespace>/items/<item>.json via these properties.
        registerProperty("eat", EatProperty.CODEC);
        registerProperty("drink", DrinkProperty.CODEC);

        FabricLoader.getInstance().getModContainer(MOD_ID).ifPresent(EatingAnimationClientMod::registerSupportPacks);
    }

    /**
     * 26.4 moved item model properties into a client registry. 26.1-26.3 keep them in a private
     * ID_MAPPER field, which is looked up by name so that one jar works on all 26.x versions.
     */
    @SuppressWarnings("unchecked")
    private static void registerProperty(String name, MapCodec<? extends RangeSelectItemModelProperty> codec) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, name);
        Field idMapper;
        try {
            idMapper = RangeSelectItemModelProperties.class.getDeclaredField("ID_MAPPER");
        } catch (NoSuchFieldException e) {
            Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, id, codec);
            return;
        }
        try {
            idMapper.setAccessible(true);
            ((ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends RangeSelectItemModelProperty>>) idMapper.get(null)).put(id, codec);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Failed to register item model property " + id, e);
        }
    }

    /**
     * Registers resourcepacks/&lt;mod id&gt; as a built-in pack for each supported mod that is installed,
     * so item definitions never reference textures of mods that are missing.
     */
    private static void registerSupportPacks(ModContainer container) {
        container.findPath("resourcepacks").ifPresent(root -> {
            try (Stream<Path> packs = Files.list(root)) {
                packs.map(pack -> pack.getFileName().toString().replace("/", ""))
                        .forEach(modId -> FabricLoader.getInstance().getModContainer(modId).ifPresent(mod ->
                                ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(MOD_ID, modId), container,
                                        Component.literal("Eating Animation: " + mod.getMetadata().getName()), PackActivationType.DEFAULT_ENABLED)));
            } catch (IOException e) {
                LOGGER.error("Failed to list Eating Animation support packs", e);
            }
        });
    }
}
