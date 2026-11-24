package net.ridez.horror.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.dimension.Avolition;
import net.ridez.horror.dimension.AvolitionLayout.Lamp;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.concurrent.CompletableFuture;

import static net.ridez.horror.dimension.AvolitionLayout.*;

// Draws Avolition (see AvolitionScene for what's in it): after the solid blocks, the scene's stone (one vertex buffer,
// built once, its light baked in), the Heroine dolls' heads (each its own small buffer, turned a little towards a
// player coming down her stretch of the long path, at most HEAD_TURN, slowly, as marble would, and slowly back once
// they've walked past her), the portal in the gatehouse's arch (a churning deep
// red, almost black) and the doorway's light (a flat warm white); after the translucent
// blocks, everything that glows, added on top of what's behind it: the wall of fire (like the surface of the sun:
// granules and threads of plasma drifting in two layers, even all over), the path lights' small glows, the lamps over
// the penny's glow, and the doorway of light's
// glow and rays, seen from all the way back down the long path. Its fog is black, and particles drift: grey flakes
// falling everywhere like snow, motes of light round the doorway.
@Mod.EventBusSubscriber(modid = HorrorMod.MOD_ID, value = Dist.CLIENT)
public class AvolitionRenderer {
    private static final ResourceLocation STONE = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/avolition_stone.png");
    private static final ResourceLocation FIRE_WALL = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/fire_wall.png");
    private static CompletableFuture<AvolitionScene> building;
    private static VertexBuffer buffer;                         // (set once everything's uploaded: the scene is ready)
    private static final java.util.List<VertexBuffer> GROUPS = new java.util.ArrayList<>();
    private static final java.util.List<Double> GROUP_TIMES = new java.util.ArrayList<>();
    private static double revealStart = -1;                     // (seconds, when the lights began coming on)
    private static Object seenLevel;
    private static final java.util.List<Lamp> LAMPS = lamps();
    private static final double HEAD_TURN = Math.toRadians(6);
    // (how fast a head turns at most, following and going back: degrees a second)
    private static final double FOLLOW_SPEED = Math.toRadians(2.0), RETURN_SPEED = Math.toRadians(0.8);
    private static final java.util.List<HeadDraw> HEADS = new java.util.ArrayList<>();
    private static long lastFrame;

    // A Heroine's head as drawn: its buffer, and where it's turned now.
    private static final class HeadDraw {
        final AvolitionScene.Head head;
        final VertexBuffer buffer;
        double yaw, pitch;

        HeadDraw(AvolitionScene.Head pHead, VertexBuffer pBuffer) {
            this.head = pHead;
            this.buffer = pBuffer;
        }
    }

    private static boolean here() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && Avolition.isIn(level);
    }

    // ---------------------------------------------------------------- the scene's mesh
    private static VertexBuffer scene() {
        if (buffer != null) {
            return buffer;
        }
        if (building == null) {
            building = CompletableFuture.supplyAsync(AvolitionScene::build, Util.backgroundExecutor());
        }
        if (!building.isDone()) {
            return null;
        }
        AvolitionScene scene = building.join();
        for (int g = 0; g < scene.groupTimes.size(); g++) {
            GROUPS.add(upload(scene.groupVertices.get(g), scene.groupCounts.get(g)));
            GROUP_TIMES.add(scene.groupTimes.get(g));
        }
        for (AvolitionScene.Head head : scene.heads) {
            HEADS.add(new HeadDraw(head, upload(head.vertices, head.vertexCount)));
        }
        Minecraft.getInstance().getTextureManager().getTexture(STONE).setFilter(true, false);
        Minecraft.getInstance().getTextureManager().getTexture(FIRE_WALL).setFilter(true, false);
        buffer = GROUPS.get(0);
        return buffer;
    }

    // ---------------------------------------------------------------- the lights coming on
    // On arriving, the screen stays black until the scene is ready (coverAlpha, drawn over everything by
    // AvolitionFade); then it's pitch black and the lights come on one after another (AvolitionScene.revealTime):
    // each with a flicker, the stretch of the way round it brightening with it.
    private static double now() {
        return Util.getMillis() / 1000.0;
    }

    // How far the light at (x, z) has come on: 0 dark, 1 full.
    public static float revealAt(double x, double z) {
        if (revealStart < 0) {
            return 0;
        }
        return flicker(now() - revealStart - AvolitionScene.revealTime(x, z));
    }

    private static float flicker(double t) {
        if (t < 0) {
            return 0;
        }
        if (t < 0.1) return 0.8F;
        if (t < 0.2) return 0.08F;
        if (t < 0.32) return 0.65F;
        if (t < 0.42) return 0.15F;
        return (float) Math.min(1, 0.6 + (t - 0.42) * 2);
    }

    // The black over the screen while the scene's being made, on arriving.
    public static float coverAlpha() {
        return here() && revealStart < 0 ? 1.0F : 0.0F;
    }

    private static VertexBuffer upload(float[] v, int count) {
        try (ByteBufferBuilder bytes = new ByteBufferBuilder(count * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize() + 256)) {
            BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int k = 0; k < count; k++) {
                int i = k * AvolitionScene.FLOATS_PER_VERTEX;
                builder.addVertex(v[i], v[i + 1], v[i + 2]).setUv(v[i + 3], v[i + 4]).setColor(v[i + 5], v[i + 6], v[i + 7], 1.0F);
            }
            MeshData mesh = builder.buildOrThrow();
            VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
            vb.bind();
            vb.upload(mesh);
            VertexBuffer.unbind();
            return vb;
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (!here()) {
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            drawSolid(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            drawGlows(event);
        }
    }

    // The camera's turn, as the game draws the level with it (its position is taken off each vertex instead).
    private static Matrix4f view(Camera pCamera) {
        return new Matrix4f().rotation(pCamera.rotation().conjugate(new Quaternionf()));
    }

    private static float time(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        return (level.getGameTime() % 240000L + event.getPartialTick()) / 20.0F;
    }

    private static void drawSolid(RenderLevelStageEvent event) {
        Vec3 cam = event.getCamera().getPosition();
        VertexBuffer mesh = scene();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        if (mesh != null) {
            RenderSystem.enableCull();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, STONE);
            Matrix4f view = view(event.getCamera()).translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
            double since = revealStart < 0 ? -1 : now() - revealStart;
            for (int g = 0; g < GROUPS.size(); g++) {
                float lit = since < 0 ? 0 : flicker(since - GROUP_TIMES.get(g));
                if (lit <= 0) {
                    continue;
                }
                RenderSystem.setShaderColor(lit, lit, lit, 1.0F);
                GROUPS.get(g).bind();
                GROUPS.get(g).drawWithShader(view, event.getProjectionMatrix(), RenderSystem.getShader());
            }
            VertexBuffer.unbind();
            heads(event, cam);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        // the doorway's light, drawn camera-relative
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.set(view(event.getCamera()));
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float t = time(event);
        float door = revealAt(GATE_X0, MID_Z);
        RenderSystem.setShaderColor(door, door, door, 1.0F);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        doorway(b, cam, t);
        draw(b);
        float gate = revealAt(PORTAL_X, MID_Z);
        RenderSystem.setShaderColor(gate, gate, gate, 1.0F);
        BufferBuilder pb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        portal(pb, cam, t);
        draw(pb);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableCull();
    }

    // ---------------------------------------------------------------- the Heroines' heads
    // Each pair of Heroines watches its own stretch of the long path: while the player is on the path coming towards
    // them (up to 30 blocks before them, from the throne's side), their heads turn towards them, slowly (FOLLOW_SPEED
    // at most), never more than HEAD_TURN; once the player's walked past, the heads go back to looking straight across,
    // slower still (RETURN_SPEED). Their eyes are carved, blank, and don't move.
    private static void heads(RenderLevelStageEvent event, Vec3 cam) {
        long now = Util.getMillis();
        double dt = lastFrame == 0 ? 0 : Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = mc.player != null ? mc.player.getEyePosition(event.getPartialTick()) : cam;
        boolean onPath = mc.player != null && Math.abs(eye.z - MID_Z) < 14;
        Matrix4f base = view(event.getCamera());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, STONE);
        for (HeadDraw h : HEADS) {
            AvolitionScene.Head head = h.head;
            double ty = 0, tp = 0;
            double before = eye.x - head.sectionX;                  // (how far the player still is from passing her)
            boolean watching = onPath && before >= 0 && before <= 30;
            if (watching) {
                // the player, in her own frame (forward +z)
                double dx = eye.x - head.pivot.x(), dy = eye.y - head.pivot.y(), dz = eye.z - head.pivot.z();
                double c = Math.cos(-head.yaw), sn = Math.sin(-head.yaw);
                double lx = dx * c + dz * sn, lz = -dx * sn + dz * c;
                ty = Mth.clamp(Math.atan2(lx, lz), -HEAD_TURN, HEAD_TURN);
                tp = Mth.clamp(Math.atan2(dy, Math.sqrt(lx * lx + lz * lz)), -HEAD_TURN, HEAD_TURN);
            }
            double speed = (watching ? FOLLOW_SPEED : RETURN_SPEED) * dt;
            h.yaw = turnTowards(h.yaw, ty, speed, dt);
            h.pitch = turnTowards(h.pitch, tp, speed, dt);
            Matrix4f m = new Matrix4f(base).translate((float) (head.pivot.x() - cam.x), (float) (head.pivot.y() - cam.y), (float) (head.pivot.z() - cam.z))
                    .rotateY((float) (head.yaw + h.yaw)).rotateX((float) -h.pitch).scale((float) head.scale);
            float lit = revealAt(head.pivot.x(), head.pivot.z());
            if (lit <= 0) {
                continue;
            }
            RenderSystem.setShaderColor(lit, lit, lit, 1.0F);
            h.buffer.bind();
            h.buffer.drawWithShader(m, event.getProjectionMatrix(), RenderSystem.getShader());
            VertexBuffer.unbind();
        }
    }

    // An angle turned towards a target, at most maxStep this frame, easing in as it gets close (so it never stops
    // with a jolt).
    private static double turnTowards(double pAngle, double pTarget, double pMaxStep, double pDt) {
        double diff = pTarget - pAngle;
        double step = Math.min(Math.abs(diff) * (1 - Math.exp(-pDt * 1.5)), pMaxStep);
        return pAngle + Math.signum(diff) * step;
    }

    // The portal in the gatehouse's arch: a churning deep red, almost black, blacker at its heart, darker rings turning
    // slowly round it (so it's plainly a way through to somewhere, not more of the fire).
    private static void portal(BufferBuilder b, Vec3 cam, float t) {
        int n = 72, rings = 9;
        double cy = (FLOOR + ARCH_SPRING + ARCH_RI) / 2 + 1, cz = MID_Z;
        double[][] edge = new double[n][];
        for (int i = 0; i < n; i++) {
            edge[i] = outline((double) i / n);
        }
        for (int k = 0; k < rings; k++) {
            double f0 = (double) k / rings, f1 = (double) (k + 1) / rings;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                double[] a = edge[i], c = edge[j];
                float[] c00 = portalColour(f0, i, n, t), c01 = portalColour(f0, j, n, t), c10 = portalColour(f1, i, n, t), c11 = portalColour(f1, j, n, t);
                double ay0 = cy + (a[0] - cy) * f0, az0 = cz + (a[1] - cz) * f0, ay1 = cy + (a[0] - cy) * f1, az1 = cz + (a[1] - cz) * f1;
                double cy0 = cy + (c[0] - cy) * f0, cz0 = cz + (c[1] - cz) * f0, cy1 = cy + (c[0] - cy) * f1, cz1 = cz + (c[1] - cz) * f1;
                vertex(b, cam, PORTAL_X, ay0, az0, c00);
                vertex(b, cam, PORTAL_X, ay1, az1, c10);
                vertex(b, cam, PORTAL_X, cy1, cz1, c11);
                vertex(b, cam, PORTAL_X, ay0, az0, c00);
                vertex(b, cam, PORTAL_X, cy1, cz1, c11);
                vertex(b, cam, PORTAL_X, cy0, cz0, c01);
            }
        }
    }

    // A point on the opening's outline, s from 0 to 1: up one side, round the arch, down the other, along the floor.
    private static double[] outline(double s) {
        double h = ARCH_SPRING - FLOOR, r = ARCH_RI, w = OPEN_Z1 - OPEN_Z0;
        double arc = Math.PI * r, total = h * 2 + arc + w, d = s * total;
        if (d < h) {
            return new double[]{FLOOR + d, OPEN_Z1};
        }
        d -= h;
        if (d < arc) {
            double a = d / r;
            return new double[]{ARCH_SPRING + Math.sin(a) * r, MID_Z + Math.cos(a) * r};
        }
        d -= arc;
        if (d < h) {
            return new double[]{ARCH_SPRING - d, OPEN_Z0};
        }
        d -= h;
        return new double[]{FLOOR, OPEN_Z0 + d};
    }

    private static float[] portalColour(double f, int i, int n, float t) {
        double a = Math.PI * 2 * i / n;
        double swirl = 0.5 + 0.5 * Math.sin(a * 3 + f * 10 - t * 1.4 + Math.sin(t * 0.5 + f * 4) * 1.5);
        double glow = Math.pow(f, 1.6) * (0.4 + 0.6 * swirl);
        return new float[]{(float) (0.03 + 0.3 * glow), (float) (0.004 * glow), (float) (0.006 * glow), 1.0F};
    }

    // The doorway of light: flat warm white, the faintest shimmer.
    private static void doorway(BufferBuilder b, Vec3 cam, float t) {
        double x = (GATE_X0 + GATE_X1) / 2;
        int nz = 7, ny = 11;
        for (int i = 0; i < nz; i++) {
            for (int j = 0; j < ny; j++) {
                double z0 = DOOR_Z0 + (DOOR_Z1 - DOOR_Z0) * i / nz, z1 = DOOR_Z0 + (DOOR_Z1 - DOOR_Z0) * (i + 1) / nz;
                double y0 = FLOOR + DOOR_H * j / ny, y1 = FLOOR + DOOR_H * (j + 1) / ny;
                float[] c0 = doorColour(z0, y0, t), c1 = doorColour(z1, y0, t), c2 = doorColour(z1, y1, t), c3 = doorColour(z0, y1, t);
                vertex(b, cam, x, y0, z0, c0);
                vertex(b, cam, x, y0, z1, c1);
                vertex(b, cam, x, y1, z1, c2);
                vertex(b, cam, x, y0, z0, c0);
                vertex(b, cam, x, y1, z1, c2);
                vertex(b, cam, x, y1, z0, c3);
            }
        }
    }

    private static float[] doorColour(double z, double y, float t) {
        double s = 0.97 + 0.03 * Math.sin(t * 0.8 + y * 0.7 + z * 0.5);
        return new float[]{(float) s, (float) (0.95 * s), (float) (0.86 * s), 1.0F};
    }

    // ---------------------------------------------------------------- glows
    private static void drawGlows(RenderLevelStageEvent event) {
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        float t = time(event);
        Vector3f look = camera.getLookVector(), up = camera.getUpVector();
        Vector3f right = new Vector3f(look).cross(up).normalize();
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.set(view(event.getCamera()));
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);

        // the wall of fire round the archway
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, FIRE_WALL);
        BufferBuilder w = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        fireWall(w, cam, t, 34, 34, 0.012, 0.004, 0, new float[]{1.0F, 0.13F, 0.05F}, 0.95F);
        fireWall(w, cam, t, 13, 13, -0.006, 0.02, 0.37, new float[]{1.0F, 0.34F, 0.1F}, 0.6F);
        draw(w);

        // glows, beams and rays
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (double ws = -AvolitionScene.WALL_S * 0.7; ws <= AvolitionScene.WALL_S * 0.7; ws += 24) {
            double[] at = AvolitionScene.wallPoint(ws);
            glow(b, cam, right, up, at[0], FLOOR + 8, at[1], 30, 1.0F, 0.16F, 0.05F, 0.07F * revealAt(at[0], at[1]));
        }
        float pulse = (float) (0.8 + 0.2 * Math.sin(t * 1.3));
        glow(b, cam, right, up, AvolitionScene.COIN_X - 0.2, AvolitionScene.COIN_Y, MID_Z, 6, 1.0F, 0.55F, 0.2F, 0.12F * pulse * revealAt(ARCH_X0, MID_Z));
        double doorX = GATE_X1 + 0.1, doorY = FLOOR + DOOR_H / 2;
        float door = revealAt(GATE_X0, MID_Z);
        glow(b, cam, right, up, doorX, doorY, MID_Z, 42, 1.0F, 0.9F, 0.7F, 0.30F * door);
        glow(b, cam, right, up, doorX, doorY, MID_Z, 13, 1.0F, 0.95F, 0.82F, 0.45F * door);
        glow(b, cam, right, up, doorX, doorY, MID_Z, 5, 1.0F, 1.0F, 0.95F, 0.6F * door);
        if (door > 0.5F) {
            rays(b, cam, t);
        }
        for (Lamp lamp : LAMPS) {                                    // (the hanging lamps)
            float lit = revealAt(lamp.x(), lamp.z());
            if (lit > 0) {
                glow(b, cam, right, up, lamp.x(), LAMP_Y, lamp.z(), 2.2, 1.0F, lamp.hell() ? 0.6F : 0.88F, lamp.hell() ? 0.36F : 0.68F, 0.45F * lit);
            }
        }
        draw(b);

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    // The wall of fire, like the surface of the sun rather than flames, and red as fire: its texture granules and
    // threads of plasma, drawn in layers at different sizes (pScaleU blocks along a repeat, pScaleV up) drifting
    // different ways (pDriftU, pDriftV repeats a second), so it seethes evenly all over. It runs behind the gatehouse,
    // level with the archway, then on along the right side and curving back, breaking up into the dark at its ends in
    // ragged, slowly creeping patches; up and down it goes on and on, curving in towards the paths above and below
    // (WALL_BEND_IN), breaking up into the dark the same way far above and below.
    private static final double WALL_MIDDLE = FLOOR + 10, WALL_REACH = 270, WALL_BEND_IN = 0.0012;

    private static void fireWall(BufferBuilder b, Vec3 cam, float t, double pScaleU, double pScaleV, double pDriftU, double pDriftV, double pPhase,
                                 float[] pColour, float pAlpha) {
        double row = 6, col = 4, span = AvolitionScene.WALL_S;
        int rows = (int) Math.round(2 * WALL_REACH / row), cols = (int) Math.round(2 * span / col);
        for (int i = 0; i < cols; i++) {
            double sa = -span + 2 * span * i / cols, sb = -span + 2 * span * (i + 1) / cols;
            double[] pa = AvolitionScene.wallPoint(sa), pb = AvolitionScene.wallPoint(sb), na = AvolitionScene.wallInward(sa), nb = AvolitionScene.wallInward(sb);
            float lit = revealAt(pa[0], pa[1]);
            if (lit <= 0) {
                continue;
            }
            for (int j = 0; j < rows; j++) {
                double ya = WALL_MIDDLE - WALL_REACH + j * row, yb = ya + row;
                float[] ca = wallColour(ya, sa, t, pColour, pAlpha * lit), cb = wallColour(yb, sa, t, pColour, pAlpha * lit);
                float[] cc = wallColour(yb, sb, t, pColour, pAlpha * lit), cd = wallColour(ya, sb, t, pColour, pAlpha * lit);
                if (ca[3] <= 0.004F && cb[3] <= 0.004F && cc[3] <= 0.004F && cd[3] <= 0.004F) {
                    continue;
                }
                double ia = WALL_BEND_IN * (ya - WALL_MIDDLE) * (ya - WALL_MIDDLE), ib = WALL_BEND_IN * (yb - WALL_MIDDLE) * (yb - WALL_MIDDLE);
                double ua = sa / pScaleU + t * pDriftU + pPhase, ub = sb / pScaleU + t * pDriftU + pPhase;
                double va = -yb / pScaleV + t * pDriftV, vb = -ya / pScaleV + t * pDriftV;
                wallVertex(b, cam, pa[0] + na[0] * ia, ya, pa[1] + na[1] * ia, ua, vb, ca);
                wallVertex(b, cam, pa[0] + na[0] * ib, yb, pa[1] + na[1] * ib, ua, va, cb);
                wallVertex(b, cam, pb[0] + nb[0] * ib, yb, pb[1] + nb[1] * ib, ub, va, cc);
                wallVertex(b, cam, pb[0] + nb[0] * ia, ya, pb[1] + nb[1] * ia, ub, vb, cd);
            }
        }
    }

    // The wall's strength at height y, s along it: full through the middle, breaking into ragged patches towards its
    // ends (creeping slowly), fading away far above and below. The colour is even all over.
    private static float[] wallColour(double y, double s, float t, float[] colour, float alpha) {
        double along = Math.max(0, Math.min(1, (Math.abs(s) / AvolitionScene.WALL_S - 0.6) / 0.4));   // (towards its ends)
        double updown = Math.max(0, Math.min(1, (Math.abs(y - WALL_MIDDLE) - 90) / (WALL_REACH - 100)));   // (towards top and bottom)
        double edge = Math.max(along, updown);
        double n = 0.6 * AvolitionScene.noise(s / 14 + t * 0.02, y / 16 - t * 0.04) + 0.4 * AvolitionScene.noise(s / 5 + 40, y / 6 - t * 0.07);
        double patch = Math.max(0, Math.min(1, (n + 0.55 - 1.65 * edge) * 3));
        return new float[]{colour[0], colour[1], colour[2], (float) (alpha * patch * (1 - updown * updown))};
    }

    private static void wallVertex(BufferBuilder b, Vec3 cam, double x, double y, double z, double u, double v, float[] c) {
        b.addVertex((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z)).setUv((float) u, (float) v).setColor(c[0], c[1], c[2], c[3]);
    }

    // A soft round glow facing the camera: bright in the middle, fading to nothing at its edge.
    private static void glow(BufferBuilder b, Vec3 cam, Vector3f right, Vector3f up, double x, double y, double z, double r,
                             float red, float green, float blue, float alpha) {
        int n = 40;
        float[] centre = {red, green, blue, alpha}, rim = {red, green, blue, 0.0F}, mid = {red, green, blue, alpha * 0.28F};
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            double m = 0.35;
            double[] p0 = offset(right, up, c0 * r * m, s0 * r * m), p1 = offset(right, up, c1 * r * m, s1 * r * m);
            double[] q0 = offset(right, up, c0 * r, s0 * r), q1 = offset(right, up, c1 * r, s1 * r);
            vertex(b, cam, x, y, z, centre);
            vertex(b, cam, x + p0[0], y + p0[1], z + p0[2], mid);
            vertex(b, cam, x + p1[0], y + p1[1], z + p1[2], mid);
            vertex(b, cam, x + p0[0], y + p0[1], z + p0[2], mid);
            vertex(b, cam, x + q0[0], y + q0[1], z + q0[2], rim);
            vertex(b, cam, x + q1[0], y + q1[1], z + q1[2], rim);
            vertex(b, cam, x + p0[0], y + p0[1], z + p0[2], mid);
            vertex(b, cam, x + q1[0], y + q1[1], z + q1[2], rim);
            vertex(b, cam, x + p1[0], y + p1[1], z + p1[2], mid);
        }
    }

    private static double[] offset(Vector3f right, Vector3f up, double a, double c) {
        return new double[]{right.x() * a + up.x() * c, right.y() * a + up.y() * c, right.z() * a + up.z() * c};
    }

    // A spotlight's beam: a faint cone from the lamp down to what it lights (at height ty).
    private static void beam(BufferBuilder b, Vec3 cam, double ax, double ay, double az, double tx, double ty, double tz, double degrees,
                             float red, float green, float blue, float alpha) {
        double h = ay - ty;
        double r = h * Math.tan(Math.toRadians(degrees)) * 0.85;
        int n = 32;
        float[] top = {red, green, blue, 0.0F}, bottom = {red, green, blue, alpha};
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            vertex(b, cam, ax, ay, az, top);
            vertex(b, cam, tx + Math.cos(a0) * r, ty + 0.02, tz + Math.sin(a0) * r, bottom);
            vertex(b, cam, tx + Math.cos(a1) * r, ty + 0.02, tz + Math.sin(a1) * r, bottom);
        }
    }

    // Rays of light spilling out of the doorway along the landing and the path, slowly breathing.
    private static void rays(BufferBuilder b, Vec3 cam, float t) {
        double x0 = GATE_X1 + 0.2;
        for (int i = 0; i < 12; i++) {
            double z0 = DOOR_Z0 + 0.8 + (DOOR_Z1 - DOOR_Z0 - 1.6) * hash01(i, 1);
            double y0 = FLOOR + 0.6 + (DOOR_H - 1.5) * hash01(i, 2);
            double len = 30 + 45 * hash01(i, 3);
            double x1 = x0 + len, z1 = MID_Z + (z0 - MID_Z) * 2.6 + (hash01(i, 4) - 0.5) * 10;
            double y1 = FLOOR + 0.3 + (y0 - FLOOR) * 0.35;
            float a = (float) (0.085 * (0.6 + 0.4 * Math.sin(t * 0.5 + i * 1.7)));
            double w0 = 0.35, w1 = 2.6;
            // turned about its own length to face the camera
            double ax = x1 - x0, ay = y1 - y0, az = z1 - z0;
            double mx = (x0 + x1) / 2 - cam.x, my = (y0 + y1) / 2 - cam.y, mz = (z0 + z1) / 2 - cam.z;
            double sx = ay * mz - az * my, sy = az * mx - ax * mz, sz = ax * my - ay * mx;
            double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl < 1e-6) {
                continue;
            }
            sx /= sl;
            sy /= sl;
            sz /= sl;
            float[] start = {1.0F, 0.94F, 0.8F, a}, end = {1.0F, 0.94F, 0.8F, 0.0F};
            vertex(b, cam, x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, start);
            vertex(b, cam, x0 + sx * w0, y0 + sy * w0, z0 + sz * w0, start);
            vertex(b, cam, x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, end);
            vertex(b, cam, x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, start);
            vertex(b, cam, x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, end);
            vertex(b, cam, x1 - sx * w1, y1 - sy * w1, z1 - sz * w1, end);
        }
    }

    private static double hash01(int a, int b) {
        return AvolitionScene.hash(a * 31 + 7, b * 17 + 3);
    }

    private static void vertex(BufferBuilder b, Vec3 cam, double x, double y, double z, float[] c) {
        b.addVertex((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z)).setColor(c[0], c[1], c[2], c[3]);
    }

    private static void draw(BufferBuilder b) {
        MeshData mesh = b.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    // ---------------------------------------------------------------- fog and particles
    @SubscribeEvent
    public static void onFogColour(ViewportEvent.ComputeFogColor event) {
        if (here()) {
            event.setRed(0.0F);
            event.setGreen(0.0F);
            event.setBlue(0.0F);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!here()) {
            seenLevel = null;
            return;
        }
        scene();                                                    // (start making the scene straight away)
        if (mc.isPaused() || mc.player == null) {
            return;
        }
        ClientLevel level = mc.level;
        if (seenLevel != level) {                                   // (just arrived: dark until it's ready, then the lights)
            seenLevel = level;
            revealStart = -1;
        }
        if (revealStart < 0 && buffer != null) {
            revealStart = now();
        }
        RandomSource random = level.random;
        Vec3 p = mc.player.position();
        // round the doorway of light
        if (p.distanceToSqr(LANDING_X, FLOOR, LANDING_Z) < 90 * 90) {
            for (int i = 0; i < 3; i++) {
                double x = GATE_X1 + random.nextDouble() * 24, z = MID_Z + (random.nextDouble() - 0.5) * 22, y = FLOOR + random.nextDouble() * 12;
                level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.01 + random.nextDouble() * 0.02, 0.005, 0);
            }
        }
        // grey flakes falling everywhere, like snow, like graphite after a fire (all round the player, from above
        // their head to below their feet, so it's always falling wherever they look)
        for (int i = 0; i < 5; i++) {
            double x = p.x + (random.nextDouble() - 0.5) * 44, z = p.z + (random.nextDouble() - 0.5) * 44, y = p.y - 6 + random.nextDouble() * 26;
            level.addParticle(net.ridez.horror.particle.ModParticles.ash_flake.get(), x, y, z, 0, 0, 0);
        }
    }
}
