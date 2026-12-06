package dev.qwxon.bitsntracks.client;

import dev.qwxon.bitsntracks.index.BitsNTracksParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.WhiteSmokeParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

public final class BntBrakeSmokeParticle {
    private static final int MIN_LIFETIME = 6;
    private static final int EXTRA_LIFETIME = 7;

    private BntBrakeSmokeParticle() {
    }

    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(BitsNTracksParticles.BRAKE_SMOKE.get(), Provider::new);
    }

    private static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final WhiteSmokeParticle.Provider smoke;

        private Provider(SpriteSet sprites) {
            this.smoke = new WhiteSmokeParticle.Provider(sprites);
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            Particle particle = this.smoke.createParticle(type, level, x, y, z, xd, yd, zd);
            if (particle != null) {
                particle.setLifetime(MIN_LIFETIME + level.getRandom().nextInt(EXTRA_LIFETIME));
            }
            return particle;
        }
    }
}
