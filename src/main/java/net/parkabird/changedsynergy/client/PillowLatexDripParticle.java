package net.parkabird.changedsynergy.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ltxprogrammer.changed.Changed;
import net.ltxprogrammer.changed.block.Pillow;
import net.ltxprogrammer.changed.client.ChangedClient;
import net.ltxprogrammer.changed.client.latexparticles.LatexParticle;
import net.ltxprogrammer.changed.client.latexparticles.LatexParticleEngine;
import net.ltxprogrammer.changed.client.latexparticles.LatexParticleProvider;
import net.ltxprogrammer.changed.client.latexparticles.LatexParticleRenderType;
import net.ltxprogrammer.changed.client.latexparticles.LatexParticleType;
import net.ltxprogrammer.changed.client.latexparticles.SetupContext;
import net.ltxprogrammer.changed.init.ChangedSounds;
import net.ltxprogrammer.changed.process.ProcessTransfur;
import net.ltxprogrammer.changed.util.Color3;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.parkabird.changedsynergy.block.TrappedPillowBlock;

import java.util.List;

/**
 * Replicates Changed's {@code LatexDripParticle} ({@code dripping_latex_new} 4-stage hang/loose/fall/land
 * sprites) anchored to a {@link TrappedPillowBlock} edge instead of a living entity bone.
 */
public final class PillowLatexDripParticle extends LatexParticle {
    private static final double GRAVITY = 0.65D;
    private static final double FRICTION = 0.98D;

    private final SpriteSet spriteSet;
    private final BlockPos anchorPos;
    private final Color3 color;
    private final float alpha;
    private final int maxTicksAttached;
    private final Vector3f surfaceNormal;

    private TextureAtlasSprite sprite;
    private double x;
    private double xo;
    private double y;
    private double yo;
    private double z;
    private double zo;
    private double xd;
    private double yd;
    private double zd;
    private int ticksAttached;
    private boolean attached = true;

    private PillowLatexDripParticle(
            SpriteSet spriteSet,
            Level level,
            BlockPos anchorPos,
            double x,
            double y,
            double z,
            Vector3f surfaceNormal,
            Color3 color,
            float alpha,
            int maxTicksAttached,
            int lifespan) {
        super(level, lifespan);
        this.spriteSet = spriteSet;
        this.anchorPos = anchorPos.immutable();
        this.x = x;
        this.xo = x;
        this.y = y;
        this.yo = y;
        this.z = z;
        this.zo = z;
        this.surfaceNormal = surfaceNormal;
        this.color = color;
        this.alpha = alpha;
        this.maxTicksAttached = maxTicksAttached;
        this.sprite = spriteSet.get(0, 3);
    }

    public static void trySpawn(Level level, BlockPos pos, BlockState state, Color3 color) {
        LatexParticleEngine engine = ChangedClient.particleSystem.getOrThrow();
        if (engine.pauseForReload()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Entity cameraEntity = mc.getCameraEntity();
        if (cameraEntity != null) {
            double distSqr = cameraEntity.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.2D, pos.getZ() + 0.5D);
            if (distSqr > ChangedClient.getAcceptableParticleDistanceSqr()) {
                return;
            }
        }
        RandomSource random = level.random;
        float yawRad = (float) Math.toRadians(180.0F - Pillow.getRot16ForState(state) * 22.5F);

        // Local coordinates relative to pillow center before rotation; half-width of pillow box is 6.5/16 = 0.40625.
        float localX;
        float localZ;
        float nx;
        float nz;
        int side = random.nextInt(4);
        float along = Mth.lerp(random.nextFloat(), -0.35F, 0.35F);
        float sideDist = 0.414F;
        switch (side) {
            case 0 -> { localX = along; localZ = -sideDist; nx = 0.0F; nz = -1.0F; }
            case 1 -> { localX = along; localZ = sideDist; nx = 0.0F; nz = 1.0F; }
            case 2 -> { localX = -sideDist; localZ = along; nx = -1.0F; nz = 0.0F; }
            default -> { localX = sideDist; localZ = along; nx = 1.0F; nz = 0.0F; }
        }
        Vector3f localPos = new Vector3f(localX, 0.0F, localZ).rotateY(yawRad);
        double worldX = pos.getX() + 0.5D + localPos.x();
        double worldZ = pos.getZ() + 0.5D + localPos.z();
        double worldY = pos.getY() + Mth.lerp(random.nextDouble(), 0.09D, 0.27D);
        // Upward rim bevel normal matches beaded latex droplets clinging to the pillow edge instead of shading sideways into shadow.
        Vector3f normal = new Vector3f(nx, 0.85F, nz).rotateY(yawRad).normalize();

        int maxTicksAttached = Mth.nextInt(random, 60, 220);
        engine.addParticle(new LatexParticleProvider<PillowLatexDripParticle>() {
            @Override
            public LatexParticleType<PillowLatexDripParticle> getParticleType() {
                return unsafeCastParticleType();
            }

            @Override
            public PillowLatexDripParticle create(SpriteSet sprites) {
                return new PillowLatexDripParticle(
                        sprites, level, pos, worldX, worldY, worldZ,
                        normal, color, 1.0F, maxTicksAttached, 100);
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static LatexParticleType<PillowLatexDripParticle> unsafeCastParticleType() {
        return (LatexParticleType) LatexParticleType.LATEX_DRIP_PARTICLE.get();
    }

    private float getSpriteSize() {
        int clamped = Math.min(ticksAttached, maxTicksAttached);
        return ((float) clamped / (float) maxTicksAttached) * 0.075F + 0.05F;
    }

    @Override
    public void tick() {
        if (!attached) {
            super.tick();
        }
        if (attached) {
            ticksAttached++;
            xo = x;
            yo = y;
            zo = z;
            if ((maxTicksAttached - ticksAttached) < 60) {
                sprite = spriteSet.get(1, 3);
            } else {
                sprite = spriteSet.get(0, 3);
            }
            if (ticksAttached > maxTicksAttached
                    || !(level.isLoaded(anchorPos) && level.getBlockState(anchorPos).getBlock() instanceof TrappedPillowBlock)) {
                attached = false;
            }
            return;
        }

        if (isOnGround) {
            sprite = spriteSet.get(3, 3);
        } else if (isOnWall) {
            sprite = spriteSet.get(1, 3);
        } else {
            sprite = spriteSet.get(2, 3);
        }

        xo = x;
        yo = y;
        zo = z;
        yd -= 0.04D * GRAVITY;
        move(xd, yd, zd);
        xd *= FRICTION;
        yd *= FRICTION;
        zd *= FRICTION;
        if (isOnWall) {
            xd *= 0.7D;
            yd *= 0.5D;
            zd *= 0.7D;
        }
        if (isOnGround) {
            xd *= 0.7D;
            zd *= 0.7D;
        }
    }

    private void move(double dx, double dy, double dz) {
        if (stoppedByCollision) {
            return;
        }
        double reqX = dx;
        double reqY = dy;
        double reqZ = dz;
        if ((dx != 0.0D || dy != 0.0D || dz != 0.0D)
                && (dx * dx + dy * dy + dz * dz) < MAXIMUM_COLLISION_VELOCITY_SQUARED) {
            // Use a slim collision point so drops clinging flush against the pillow side don't snag on its box.
            AABB collisionBox = AABB.ofSize(new Vec3(x, y, z), 0.012D, 0.012D, 0.012D);
            Vec3 moved = Entity.collideBoundingBox(null, new Vec3(dx, dy, dz), collisionBox, level, List.of());
            dx = moved.x;
            dy = moved.y;
            dz = moved.z;
        }
        if (dx != 0.0D || dy != 0.0D || dz != 0.0D) {
            x += dx;
            y += dy;
            z += dz;
        }
        if (Math.abs(reqY) >= 1.0E-5D && Math.abs(dy) < 1.0E-5D) {
            stoppedByCollision = true;
        }
        boolean prevGround = isOnGround;
        boolean prevWall = isOnWall;
        isOnGround = reqY != dy && reqY < 0.0D;
        if (reqX != dx) {
            xd = 0.0D;
        }
        if (reqZ != dz) {
            zd = 0.0D;
        }
        if (!isOnWall) {
            isOnWall = (reqX != dx && Math.abs(reqX) > 1.0E-5D && dx == 0.0D)
                    || (reqZ != dz && Math.abs(reqZ) > 1.0E-5D && dz == 0.0D);
        }
        if ((!prevWall && isOnWall) || (!prevGround && isOnGround)) {
            onCollide();
        }
    }

    @Override
    public void onCollide() {
        var player = Minecraft.getInstance().player;
        level.playLocalSound(
                x, y, z,
                ChangedSounds.LATEX_DRIP.get(),
                ProcessTransfur.isPlayerTransfurred(player) ? SoundSource.AMBIENT : SoundSource.HOSTILE,
                0.05F, 1.0F, true);
    }

    @Override
    public ParticleRenderType getRenderType() {
        if (Changed.config.client.renderDripParticlesWithNormal.get()) {
            return alpha >= 1.0F
                    ? LatexParticleRenderType.LATEX_PARTICLE_SHEET_3D_OPAQUE
                    : LatexParticleRenderType.LATEX_PARTICLE_SHEET_3D_TRANSLUCENT;
        }
        return LatexParticleRenderType.LATEX_PARTICLE_SHEET_OPAQUE;
    }

    @Override
    public AABB getBoundingBox() {
        float size = getSpriteSize();
        return AABB.ofSize(new Vec3(x, y, z), size, size, size);
    }

    @Override
    public void renderFromLayer(MultiBufferSource buffers, float partialTick) {
        // Rendered by LatexParticleEngine in world stage via renderFromEvent.
    }

    @Override
    public void renderFromEvent(
            VertexConsumer consumer, Camera camera, float partialTick, SetupContext context) {
        if (context == SetupContext.FIRST_PERSON || sprite == null) {
            return;
        }
        Vec3 camPos = camera.getPosition();
        float rx = (float) ((attached ? x : Mth.lerp(partialTick, xo, x)) - camPos.x());
        float ry = (float) ((attached ? y : Mth.lerp(partialTick, yo, y)) - camPos.y());
        float rz = (float) ((attached ? z : Mth.lerp(partialTick, zo, z)) - camPos.z());

        float size = getSpriteSize();
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();

        Vector3f[] corners = new Vector3f[]{
                new Vector3f(-1.0F, -1.0F, 0.0F),
                new Vector3f(-1.0F, 1.0F, 0.0F),
                new Vector3f(1.0F, 1.0F, 0.0F),
                new Vector3f(1.0F, -1.0F, 0.0F)
        };
        for (Vector3f corner : corners) {
            camera.rotation().transform(corner);
            corner.mul(size);
            corner.add(rx, ry, rz);
        }

        BlockPos lightPos = BlockPos.containing(x, y, z);
        int light = level.isLoaded(lightPos) ? LevelRenderer.getLightColor(level, lightPos) : 0;

        if (Changed.config.client.renderDripParticlesWithNormal.get()) {
            // LevelRenderer transforms world normals into view space via rotateX(xRot) * rotateY(yRot + 180).
            // camera.rotation().transformInverse omits the 180 Y offset and inverts pitch, plunging attached drops into ambient shadow.
            Vector3f viewNormal;
            if (attached) {
                Quaternionf worldToView = new Quaternionf()
                        .rotateX(camera.getXRot() * Mth.DEG_TO_RAD)
                        .rotateY((camera.getYRot() + 180.0F) * Mth.DEG_TO_RAD);
                viewNormal = worldToView.transform(surfaceNormal, new Vector3f()).normalize();
            } else {
                viewNormal = new Vector3f(0.0F, 0.0F, 1.0F);
            }
            float nx = viewNormal.x();
            float ny = viewNormal.y();
            float nz = viewNormal.z();
            int overlay = OverlayTexture.NO_OVERLAY;

            emit3D(consumer, corners[0], u1, v1, light, overlay, nx, ny, nz);
            emit3D(consumer, corners[1], u1, v0, light, overlay, nx, ny, nz);
            emit3D(consumer, corners[2], u0, v0, light, overlay, nx, ny, nz);
            emit3D(consumer, corners[3], u0, v1, light, overlay, nx, ny, nz);
        } else {
            emit2D(consumer, corners[0], u1, v1, light);
            emit2D(consumer, corners[1], u1, v0, light);
            emit2D(consumer, corners[2], u0, v0, light);
            emit2D(consumer, corners[3], u0, v1, light);
        }
    }

    private void emit3D(
            VertexConsumer consumer, Vector3f pos, float u, float v,
            int light, int overlay, float nx, float ny, float nz) {
        consumer.vertex(pos.x(), pos.y(), pos.z())
                .color(color.red(), color.green(), color.blue(), alpha)
                .uv(u, v)
                .overlayCoords(overlay)
                .uv2(light)
                .normal(nx, ny, nz)
                .endVertex();
    }

    private void emit2D(VertexConsumer consumer, Vector3f pos, float u, float v, int light) {
        consumer.vertex(pos.x(), pos.y(), pos.z())
                .uv(u, v)
                .color(color.red(), color.green(), color.blue(), alpha)
                .uv2(light)
                .endVertex();
    }
}
