package net.ridez.horror.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.particle.ModParticles;

// A grey flake drifting down, swaying a little, like graphite after a fire (Avolition's ash). Drawn at its own shade
// whatever the light, since Avolition has none.
public class AshFlakeParticle extends TextureSheetParticle {
    private final float sway, swaySpeed;

    protected AshFlakeParticle(ClientLevel pLevel, double pX, double pY, double pZ, SpriteSet pSprites) {
        super(pLevel, pX, pY, pZ);
        this.pickSprite(pSprites);
        float grey = 0.32F + this.random.nextFloat() * 0.3F;
        this.setColor(grey, grey, grey * 1.02F);
        this.quadSize = 0.04F + this.random.nextFloat() * 0.06F;
        this.lifetime = 160 + this.random.nextInt(120);
        this.gravity = 0.0F;
        this.xd = 0;
        this.zd = 0;
        this.yd = -0.025 - this.random.nextDouble() * 0.025;
        this.sway = this.random.nextFloat() * 6.28F;
        this.swaySpeed = 0.05F + this.random.nextFloat() * 0.05F;
        this.hasPhysics = false;
    }

    @Override
    public void tick() {
        super.tick();
        this.xd = Math.sin(this.age * this.swaySpeed + this.sway) * 0.012;
        this.zd = Math.cos(this.age * this.swaySpeed * 0.8 + this.sway) * 0.012;
        this.yd = Math.min(this.yd, -0.02);
        if (this.age > this.lifetime - 20) {
            this.alpha = (this.lifetime - this.age) / 20.0F;
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float pPartialTick) {
        return 0xF000F0;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet pSprites) {
            this.sprites = pSprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType pType, ClientLevel pLevel, double pX, double pY, double pZ, double pDx, double pDy, double pDz) {
            return new AshFlakeParticle(pLevel, pX, pY, pZ, this.sprites);
        }
    }

    @Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Registration {
        @SubscribeEvent
        public static void onRegister(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(ModParticles.ash_flake.get(), Provider::new);
        }
    }
}
