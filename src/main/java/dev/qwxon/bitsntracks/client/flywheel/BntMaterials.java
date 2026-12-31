package dev.qwxon.bitsntracks.client.flywheel;

import dev.engine_room.flywheel.api.material.CutoutShader;
import dev.engine_room.flywheel.api.material.LightShader;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.material.MaterialShaders;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleLightShader;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.material.SimpleMaterialShaders;
import dev.engine_room.flywheel.lib.material.StandardMaterialShaders;
import dev.qwxon.bitsntracks.BitsNTracks;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class BntMaterials {
    private static final LightShader LIGHT = new SimpleLightShader(BitsNTracks.asResource("light/flat_when_embedded.glsl"));
    private static final MaterialShaders CUTOUT = shaders("material/cutout.frag");
    private static final MaterialShaders CUTOUT_MIPPED = shaders("material/cutout_mipped.frag");
    private static final Map<Material, Material> CONVERTED = new ConcurrentHashMap<>();

    private BntMaterials() {
    }

    static Material own(Material material) {
        return CONVERTED.computeIfAbsent(material, BntMaterials::convert);
    }

    private static Material convert(Material material) {
        SimpleMaterial.Builder own = SimpleMaterial.builderOf(material).light(LIGHT);
        CutoutShader cutout = material.cutout();
        if (material.shaders() == StandardMaterialShaders.DEFAULT && (cutout == CutoutShaders.ONE_TENTH || cutout == CutoutShaders.HALF)) {
            own.cutout(CutoutShaders.OFF).shaders(cutout == CutoutShaders.HALF ? CUTOUT_MIPPED : CUTOUT);
        }
        return own.build();
    }

    private static MaterialShaders shaders(String fragment) {
        return new SimpleMaterialShaders(StandardMaterialShaders.DEFAULT.vertexSource(), BitsNTracks.asResource(fragment));
    }
}
