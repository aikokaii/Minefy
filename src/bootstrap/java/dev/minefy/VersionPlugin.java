package dev.minefy;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Resolve only the mixins built for the current client, before loading game classes. */
public final class VersionPlugin implements IMixinConfigPlugin {
    @Override public List<String> getMixins() {
        var version = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
        String prefix = switch (version) {
            case "26.1", "26.1.1", "26.1.2" -> "mc261.";
            case "26.2" -> "mc262.";
            case "26.3" -> "mc263.";
            case "26.4", "26.4.1" -> "mc264.";
            default -> throw new IllegalStateException("Unsupported Minecraft version " + version);
        };
        return List.of(prefix + "MenuMixin", prefix + "MusicMixin", prefix + "EngineMixin");
    }

    @Override public void onLoad(String pkg) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String name, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String name, ClassNode node, String mixin, IMixinInfo info) {}
}
