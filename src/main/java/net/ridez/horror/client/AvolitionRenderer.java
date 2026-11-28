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
    private static final ResourceLocation MARBLE = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/statue_marble.png");
    // each material's texture (AvolitionScene.STONE_MAT, ASHLAR, PAVING, GATE_STONE_MAT, LAMP_MAT)
    private static final ResourceLocation[] MATERIAL_TEXTURES = {
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/avolition_stone.png"),
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/avolition_ashlar.png"),
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/avolition_paving.png"),
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/avolition_gate_stone.png"),
            ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/avolition_stone.png")};
    private static final java.util.List<Integer> GROUP_MATERIALS = new java.util.ArrayList<>();
    private static final ResourceLocation GUARD_STONE = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/guardian_stone.png");
    private static final ResourceLocation FIRE_WALL = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/environment/fire_wall.png");
    private static CompletableFuture<AvolitionScene> building;
    private static VertexBuffer buffer;                         // (set once everything's uploaded: the scene is ready)
    private static final java.util.List<VertexBuffer> GROUPS = new java.util.ArrayList<>();
    private static final java.util.List<Double> GROUP_TIMES = new java.util.ArrayList<>();
    private static double revealStart = -1;                     // (seconds, when the lights began coming on)
    private static boolean skipReveal;                          // (this player has seen it light up before: it's just lit)
    // The heaven side crumbling (the bad ending): when it began (-1 not; -infinity long gone), each heaven-side group
    // vanishing in turn from the doorway back towards the plaza over CRUMBLE_SECONDS, broken into falling stones.
    private static final double CRUMBLE_SECONDS = net.ridez.horror.dimension.AvolitionFinale.CRUMBLE_TICKS / 20.0;
    private static double crumbleStart = -1;
    private static final java.util.List<Boolean> GROUP_HEAVEN = new java.util.ArrayList<>();
    private static final java.util.List<float[]> GROUP_BOUNDS = new java.util.ArrayList<>();
    private static final java.util.List<float[]> GROUP_VERTS = new java.util.ArrayList<>();      // (kept for crumbling)
    private static final java.util.List<Integer> GROUP_COUNTS = new java.util.ArrayList<>();
    private static final java.util.Set<Integer> CRUMBLED = new java.util.HashSet<>();
    // (as each piece crumbles, a light flares where it stood and fades over CRUMBLE_LIGHT seconds, so the fall is seen:
    // when, x, y, z, radius)
    private static final java.util.List<double[]> CRUMBLE_LIGHTS = new java.util.ArrayList<>();
    private static final double CRUMBLE_LIGHT = 3.0;
    private static final java.util.List<double[]> STONES = new java.util.ArrayList<>();   // (x, y, z, vx, vy, vz, size, ax, ay, az, angle, spin, material)
    private static double heavenFirst = 0, heavenLast = 1;
    private static long lastStonesMillis;
    private static Object seenLevel;
    private static final java.util.List<Lamp> LAMPS = lamps();
    private static final double HEAD_TURN = Math.toRadians(40), HEAD_TILT = Math.toRadians(14), POCKET = 30;
    // (how fast a head turns at most, following and going back: degrees a second)
    private static final double FOLLOW_SPEED = Math.toRadians(6.0), RETURN_SPEED = Math.toRadians(2.0);
    private static final java.util.List<HeadDraw> HEADS = new java.util.ArrayList<>();
    private static final java.util.List<AvolitionScene.Piece> GUARDIANS = new java.util.ArrayList<>();
    private static final java.util.List<Bands> GUARDIAN_BANDS = new java.util.ArrayList<>();
    private static long lastFrame;

    // A Heroine as drawn: her head's buffer and where it's turned now, and the rest of her.
    private static final class HeadDraw {
        final AvolitionScene.Head head;
        final VertexBuffer buffer;
        Bands body;                                             // (the rest of her, cut into bands for her crumbling)
        float[] headWorld;                                      // (her head where it stands: for her crumbling)
        double yaw, pitch;

        HeadDraw(AvolitionScene.Head pHead, VertexBuffer pBuffer) {
            this.head = pHead;
            this.buffer = pBuffer;
        }
    }

    // A statue cut into level bands (top first), each its own buffer, so it can crumble a band at a time from the top
    // while what's below stays exactly as it stands.
    private static final class Bands {
        final VertexBuffer[] buffers;
        final float[][] vertices;
        final int[] counts;
        final float[][] boxes;
        final float[] box;
        final int total;

        Bands(float[] v, int count) {
            int f = AvolitionScene.FLOATS_PER_VERTEX;
            this.total = count;
            this.box = bounds(v, count, -Double.MAX_VALUE);
            double bottom = this.box[1], height = Math.max(0.01, this.box[4] - bottom);
            int n = Mth.clamp((int) Math.round(height / 1.2), 6, 18);
            java.util.List<java.util.List<Integer>> quads = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) {
                quads.add(new java.util.ArrayList<>());
            }
            for (int q = 0; q + 3 < count; q += 4) {                    // (each quad in the band its middle is in)
                double y = 0;
                for (int k = 0; k < 4; k++) {
                    y += v[(q + k) * f + 1] / 4.0;
                }
                int band = Mth.clamp((int) ((this.box[4] - y) / height * n), 0, n - 1);
                quads.get(band).add(q);
            }
            this.buffers = new VertexBuffer[n];
            this.vertices = new float[n][];
            this.counts = new int[n];
            this.boxes = new float[n][];
            for (int i = 0; i < n; i++) {
                java.util.List<Integer> list = quads.get(i);
                float[] out = new float[list.size() * 4 * f];
                for (int j = 0; j < list.size(); j++) {
                    System.arraycopy(v, list.get(j) * f, out, j * 4 * f, 4 * f);
                }
                this.vertices[i] = out;
                this.counts[i] = list.size() * 4;
                this.boxes[i] = bounds(out, this.counts[i], -Double.MAX_VALUE);
                this.buffers[i] = this.counts[i] > 0 ? upload(out, this.counts[i]) : null;
            }
        }

        // Draws the bands from the given one down (those above have crumbled).
        void draw(int pFrom, Matrix4f pView, Matrix4f pProjection) {
            for (int i = pFrom; i < this.buffers.length; i++) {
                if (this.buffers[i] != null) {
                    this.buffers[i].bind();
                    this.buffers[i].drawWithShader(pView, pProjection, RenderSystem.getShader());
                }
            }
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
            GROUP_MATERIALS.add(scene.groupMaterials.get(g));
            GROUP_HEAVEN.add(scene.groupHeaven.get(g));
            GROUP_VERTS.add(scene.groupVertices.get(g));
            GROUP_COUNTS.add(scene.groupCounts.get(g));
            float[] v = scene.groupVertices.get(g), box = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
            for (int k = 0; k < scene.groupCounts.get(g); k++) {
                for (int m = 0; m < 3; m++) {
                    float c = v[k * AvolitionScene.FLOATS_PER_VERTEX + m];
                    box[m] = Math.min(box[m], c);
                    box[m + 3] = Math.max(box[m + 3], c);
                }
            }
            GROUP_BOUNDS.add(box);
        }
        double first = Double.MAX_VALUE, last = -Double.MAX_VALUE;
        for (int g = 0; g < GROUP_TIMES.size(); g++) {
            if (GROUP_HEAVEN.get(g)) {
                first = Math.min(first, GROUP_TIMES.get(g));
                last = Math.max(last, GROUP_TIMES.get(g));
            }
        }
        heavenFirst = first;
        heavenLast = Math.max(first + 0.01, last);
        for (AvolitionScene.Head head : scene.heads) {
            HeadDraw draw = new HeadDraw(head, upload(head.vertices, head.vertexCount));
            draw.body = new Bands(head.bodyVertices, head.bodyCount);
            draw.headWorld = headInWorld(head);
            HEADS.add(draw);
        }
        Minecraft.getInstance().getTextureManager().getTexture(STONE).setFilter(true, false);
        Minecraft.getInstance().getTextureManager().getTexture(FIRE_WALL).setFilter(true, false);
        for (AvolitionScene.Piece piece : scene.guardianPieces) {
            GUARDIANS.add(piece);
            GUARDIAN_BANDS.add(new Bands(piece.vertices, piece.count));
        }
        for (ResourceLocation texture : MATERIAL_TEXTURES) {
            Minecraft.getInstance().getTextureManager().getTexture(texture).setFilter(true, false);
        }
        Minecraft.getInstance().getTextureManager().getTexture(MARBLE).setFilter(true, false);
        Minecraft.getInstance().getTextureManager().getTexture(GUARD_STONE).setFilter(true, false);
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

    // Arriving (the server says): seen it light up before? (then it's just lit) and is the heaven side gone?
    public static void arrive(boolean pLit, boolean pHeavenGone) {
        skipReveal = pLit;
        revealStart = -1;
        seenLevel = Minecraft.getInstance().level;
        FinaleOverlay.heavenClosed = pHeavenGone;
        crumbleStart = pHeavenGone ? Double.NEGATIVE_INFINITY : -1;
        CRUMBLED.clear();
        BANDS_GONE.clear();
        STONES.clear();
    }

    // The heaven side starts to crumble now (or, pStart false, it's all back).
    public static void crumble(boolean pStart) {
        crumbleStart = pStart ? now() : -1;
        CRUMBLED.clear();
        BANDS_GONE.clear();
        STONES.clear();
        CRUMBLE_LIGHTS.clear();
    }

    // (the statues' stones: in the Heroines' marble, the guardians' darker stone; numbered after the scene's materials)
    private static final int MARBLE_STONES = 5, GUARD_STONE_STONES = 6;

    // The box round some vertices (world units; pTop caps how high it reaches, for a Heroine whose head is drawn apart).
    private static float[] bounds(float[] v, int count, double pTop) {
        float[] box = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int k = 0; k < count; k++) {
            for (int m = 0; m < 3; m++) {
                float c = v[k * AvolitionScene.FLOATS_PER_VERTEX + m];
                box[m] = Math.min(box[m], c);
                box[m + 3] = Math.max(box[m + 3], c);
            }
        }
        if (pTop > -Double.MAX_VALUE) {
            box[4] = Math.max(box[4], (float) pTop);
        }
        return box;
    }

    // How much of this statue (on the heaven side, at x, z) has crumbled away: the number of its bands gone, from the
    // top. When the crumbling reaches its stretch it comes apart a band at a time, top down, over STATUE_COMING_APART
    // seconds, so it keeps its shape to the last: each band, as it goes, breaks into small pieces of its own surface
    // (its own colour and light) that fall into the void, while everything below stays exactly as it was. pTop (a
    // Heroine's head, apart from her body; or null) goes with the top band.
    private static final double STATUE_COMING_APART = 4.0;
    private static final java.util.Map<Integer, Integer> BANDS_GONE = new java.util.HashMap<>();

    private static int statueGone(int pKey, double pX, double pZ, Bands pBands, int pStones, float[] pTop, int pTopCount, int pPieces) {
        int n = pBands.buffers.length;
        if (crumbleStart == -1) {
            return 0;
        }
        if (crumbleStart == Double.NEGATIVE_INFINITY) {
            return n;
        }
        double at = crumbleStart + (heavenLast - AvolitionScene.revealTime(pX, pZ)) / (heavenLast - heavenFirst) * CRUMBLE_SECONDS;
        if (now() < at) {
            return 0;
        }
        int gone = Math.min(n, 1 + (int) ((now() - at) / STATUE_COMING_APART * n));
        int was = BANDS_GONE.getOrDefault(pKey, 0);
        if (was == 0) {
            crumbleLight(pBands.box, 45);
        }
        double each = (double) pPieces / Math.max(1, pBands.total + pTopCount);
        for (int i = was; i < gone; i++) {
            if (i == 0 && pTop != null) {
                shatter(pTop, pTopCount, bounds(pTop, pTopCount, -Double.MAX_VALUE), Math.max(4, (int) (each * pTopCount)), 0.5, 1.0,
                        pStones, 0.3, FLOOR - 70);
            }
            shatter(pBands.vertices[i], pBands.counts[i], pBands.boxes[i], Math.max(pBands.counts[i] > 0 ? 3 : 0, (int) (each * pBands.counts[i])),
                    0.5, 1.0, pStones, 0.3, FLOOR - 70);
        }
        if (gone > was) {
            BANDS_GONE.put(pKey, gone);
        }
        return gone;
    }

    // A Heroine's head's vertices placed where it stands (facing straight across), for her crumbling.
    private static float[] headInWorld(AvolitionScene.Head pHead) {
        int f = AvolitionScene.FLOATS_PER_VERTEX;
        float[] out = java.util.Arrays.copyOf(pHead.vertices, pHead.vertexCount * f);
        double c = Math.cos(pHead.yaw), sn = Math.sin(pHead.yaw);
        for (int k = 0; k < pHead.vertexCount; k++) {
            double x = out[k * f] * pHead.scale, y = out[k * f + 1] * pHead.scale, z = out[k * f + 2] * pHead.scale;
            out[k * f] = (float) (pHead.pivot.x() + x * c + z * sn);
            out[k * f + 1] = (float) (pHead.pivot.y() + y);
            out[k * f + 2] = (float) (pHead.pivot.z() - x * sn + z * c);
        }
        return out;
    }

    // Has this lamp (on the heaven side) fallen? (A moment after its stretch crumbled, as the light there goes.)
    private static boolean lampFallen(Lamp pLamp) {
        if (crumbleStart == -1 || pLamp.x() >= PLAZA_X - PLAZA_R - 1) {
            return false;
        }
        if (crumbleStart == Double.NEGATIVE_INFINITY) {
            return true;
        }
        double at = crumbleStart + (heavenLast - AvolitionScene.revealTime(pLamp.x(), pLamp.z())) / (heavenLast - heavenFirst) * CRUMBLE_SECONDS;
        return now() >= at + CRUMBLE_LIGHT;
    }

    // Has this group (a stretch of the heaven side) crumbled away yet? (The first time it has, it breaks into stones.)
    private static boolean crumbled(int g) {
        if (crumbleStart == -1 || !GROUP_HEAVEN.get(g)) {
            return false;
        }
        if (crumbleStart == Double.NEGATIVE_INFINITY) {
            return true;
        }
        if (GROUP_MATERIALS.get(g) == AvolitionScene.LAMP_MAT) {
            return lampDrop(g) > 160;                                   // (its lamps drop whole: see lampDrop)
        }
        double at = crumbleStart + (heavenLast - GROUP_TIMES.get(g)) / (heavenLast - heavenFirst) * CRUMBLE_SECONDS;
        if (now() < at) {
            return false;
        }
        if (CRUMBLED.add(g)) {
            breakUp(g);
            crumbleLight(GROUP_BOUNDS.get(g), 26);
        }
        return true;
    }

    // How far a stretch of the heaven side's hanging lamps has dropped (blocks): as the light there goes out, a moment
    // after the stretch crumbled, their chains snap and they fall into the void whole, just as they hung.
    private static double lampDrop(int g) {
        if (crumbleStart == -1 || !GROUP_HEAVEN.get(g)) {
            return 0;
        }
        if (crumbleStart == Double.NEGATIVE_INFINITY) {
            return Double.MAX_VALUE;
        }
        double at = crumbleStart + (heavenLast - GROUP_TIMES.get(g)) / (heavenLast - heavenFirst) * CRUMBLE_SECONDS + CRUMBLE_LIGHT;
        double t = now() - at;
        return t <= 0 ? 0 : 9 * t * t;
    }

    // A stretch of the heaven side coming apart: pieces of its own surface (where it was, its own colour and light),
    // loosening from the top down over a second and falling away into the dark.
    private static void breakUp(int g) {
        int count = GROUP_COUNTS.get(g);
        shatter(GROUP_VERTS.get(g), count, GROUP_BOUNDS.get(g), (int) Mth.clamp(count / 80, 10, 70), 0.9, 1.8, GROUP_MATERIALS.get(g), 1.0,
                FLOOR - 30);
    }

    // Pieces from a surface's vertices (world units; the box round it), each pSmall to pLarge blocks across, of the given
    // stone, keeping the surface's colour where it was taken; still at first, loosening from the top of the box down
    // over pSpread seconds (none taken from below pLowest).
    private static void shatter(float[] v, int count, float[] box, int n, double pSmall, double pLarge, int pStones, double pSpread, double pLowest) {
        if (count <= 0 || n <= 0) {
            return;
        }
        RandomSource random = RandomSource.create();
        double top = box[4], bottom = Math.max(box[1], pLowest), now = now();
        int made = 0;
        for (int tries = 0; tries < n * 6 && made < n; tries++) {
            int k = random.nextInt(count) * AvolitionScene.FLOATS_PER_VERTEX;
            if (v[k + 1] < pLowest) {
                continue;
            }
            made++;
            double ax = random.nextDouble() - 0.5, ay = random.nextDouble() - 0.5, az = random.nextDouble() - 0.5, al = Math.sqrt(ax * ax + ay * ay + az * az) + 1e-6;
            double release = now + Mth.clamp((top - v[k + 1]) / Math.max(1, top - bottom), 0, 1) * pSpread + random.nextDouble() * 0.25;
            STONES.add(new double[]{v[k], v[k + 1], v[k + 2],
                    (random.nextDouble() - 0.5) * 1.6, random.nextDouble() * 1.0, (random.nextDouble() - 0.5) * 1.6,
                    pSmall + random.nextDouble() * (pLarge - pSmall), ax / al, ay / al, az / al, random.nextDouble() * Math.PI * 2,
                    (random.nextDouble() - 0.5) * 4, pStones, v[k + 5], v[k + 6], v[k + 7], release});
        }
    }

    private static void crumbleLight(float[] box, double pMaxRadius) {
        double cx = (box[0] + box[3]) / 2, cz = (box[2] + box[5]) / 2, cy = Math.min((box[1] + box[4]) / 2, FLOOR + 6);
        double r = Math.min(pMaxRadius, 6 + Math.max(box[3] - box[0], box[5] - box[2]));
        CRUMBLE_LIGHTS.add(new double[]{now(), cx, Math.max(cy, FLOOR - 30), cz, r});
    }

    // The falling stones: under gravity, turning, gone once they've fallen far into the dark.
    private static void stones(Vec3 cam) {
        long ms = Util.getMillis();
        double dt = lastStonesMillis == 0 ? 0 : Math.min(0.1, (ms - lastStonesMillis) / 1000.0);
        lastStonesMillis = ms;
        if (STONES.isEmpty()) {
            return;
        }
        STONES.removeIf(st -> st[1] < FLOOR - 160);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        ResourceLocation[] textures = {MATERIAL_TEXTURES[0], MATERIAL_TEXTURES[1], MATERIAL_TEXTURES[2], MATERIAL_TEXTURES[3], MATERIAL_TEXTURES[4], MARBLE, GUARD_STONE};
        for (int mat = 0; mat < textures.length; mat++) {
            RenderSystem.setShaderTexture(0, textures[mat]);
            BufferBuilder b = null;
            for (double[] st : STONES) {
                if ((int) st[12] != mat) {
                    continue;
                }
                if (b == null) {
                    b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                }
                if (now() >= st[16]) {                                  // (still, where it was, until it loosens)
                    st[4] -= 18 * dt;
                    st[0] += st[3] * dt;
                    st[1] += st[4] * dt;
                    st[2] += st[5] * dt;
                    st[10] += st[11] * dt;
                }
                stone(b, cam, st);
            }
            if (b != null) {
                draw(b);
            }
        }
    }

    // One stone: a cube turned about its own axis.
    private static void stone(BufferBuilder b, Vec3 cam, double[] st) {
        Quaternionf turn = new Quaternionf().rotateAxis((float) st[10], (float) st[7], (float) st[8], (float) st[9]);
        float h = (float) (st[6] / 2);
        float lit = revealAt(st[0], st[2]);                                    // (the colour and light where it was)
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        float[] light = {0.7F, 1.0F, 0.85F, 0.85F, 0.6F, 0.75F};
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            c[i] = turn.transform(new Vector3f((i & 1) == 0 ? -h : h, (i & 2) == 0 ? -h : h, (i & 4) == 0 ? -h : h));
        }
        float uvs = (float) (st[6] / 4);
        for (int f = 0; f < 6; f++) {
            float s = lit * (0.75F + 0.25F * light[f]);
            float[][] uv = {{0, 0}, {uvs, 0}, {uvs, uvs}, {0, uvs}};
            for (int k = 0; k < 4; k++) {
                Vector3f p = c[faces[f][k]];
                b.addVertex((float) (st[0] + p.x - cam.x), (float) (st[1] + p.y - cam.y), (float) (st[2] + p.z - cam.z))
                        .setUv(uv[k][0], uv[k][1]).setColor((float) st[13] * s, (float) st[14] * s, (float) st[15] * s, 1.0F);
            }
        }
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
                if (lit <= 0 || crumbled(g)) {
                    continue;
                }
                RenderSystem.setShaderColor(lit, lit, lit, 1.0F);
                RenderSystem.setShaderTexture(0, MATERIAL_TEXTURES[GROUP_MATERIALS.get(g)]);
                double drop = GROUP_MATERIALS.get(g) == AvolitionScene.LAMP_MAT ? lampDrop(g) : 0;
                GROUPS.get(g).bind();
                GROUPS.get(g).drawWithShader(drop > 0 ? new Matrix4f(view).translate(0, (float) -drop, 0) : view,
                        event.getProjectionMatrix(), RenderSystem.getShader());
            }
            RenderSystem.setShaderTexture(0, GUARD_STONE);                  // the guardians, in their own darker stone
            for (int g = 0; g < GUARDIANS.size(); g++) {
                AvolitionScene.Piece piece = GUARDIANS.get(g);
                float lit = revealAt(piece.x, piece.z);
                if (lit <= 0) {
                    continue;
                }
                Bands bands = GUARDIAN_BANDS.get(g);
                int gone = statueGone(100000 + g, piece.x, piece.z, bands, GUARD_STONE_STONES, null, 0, 700);
                RenderSystem.setShaderColor(lit, lit, lit, 1.0F);
                bands.draw(gone, view, event.getProjectionMatrix());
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
        float door = FinaleOverlay.heavenClosed ? 0 : revealAt(GATE_X0, MID_Z);   // (dark once it has crumbled)
        RenderSystem.setShaderColor(door, door, door, 1.0F);
        BufferBuilder b;
        if (!FinaleOverlay.heavenClosed) {
            b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            doorway(b, cam, t);
            draw(b);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);           // (the doorway's dimming mustn't darken the stones)
        stones(cam);
        RenderSystem.setShaderColor(door, door, door, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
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
    // Each pair of Heroines watches its own pocket of the long path, between the two pairs of guardians either side of
    // them (POCKET blocks each way): all the while the player is on the path in it, their heads follow them, slowly
    // (FOLLOW_SPEED at most, easing in), turning either way up to HEAD_TURN and tipping up or down up to HEAD_TILT;
    // once the player's out of the pocket, the heads go back to looking straight across, slower still (RETURN_SPEED),
    // never snapping. Their eyes are carved, blank, and don't move.
    private static void heads(RenderLevelStageEvent event, Vec3 cam) {
        long now = Util.getMillis();
        double dt = lastFrame == 0 ? 0 : Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = mc.player != null ? mc.player.getEyePosition(event.getPartialTick()) : cam;
        boolean onPath = mc.player != null && Math.abs(eye.z - MID_Z) < 14;
        Matrix4f base = view(event.getCamera());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, MARBLE);
        Matrix4f world = new Matrix4f(base).translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
        for (HeadDraw h : HEADS) {
            AvolitionScene.Head head = h.head;
            double ty = 0, tp = 0;
            boolean watching = onPath && Math.abs(eye.x - head.sectionX) <= POCKET;
            if (watching) {
                // the player, in her own frame (forward +z)
                double dx = eye.x - head.pivot.x(), dy = eye.y - head.pivot.y(), dz = eye.z - head.pivot.z();
                double c = Math.cos(-head.yaw), sn = Math.sin(-head.yaw);
                double lx = dx * c + dz * sn, lz = -dx * sn + dz * c;
                ty = Mth.clamp(Math.atan2(lx, lz), -HEAD_TURN, HEAD_TURN);
                tp = Mth.clamp(Math.atan2(dy, Math.sqrt(lx * lx + lz * lz)), -HEAD_TILT, HEAD_TILT);
            }
            double speed = (watching ? FOLLOW_SPEED : RETURN_SPEED) * dt;
            h.yaw = turnTowards(h.yaw, ty, speed, dt);
            h.pitch = turnTowards(h.pitch, tp, speed, dt);
            float lit = revealAt(head.pivot.x(), head.pivot.z());
            if (lit <= 0) {
                continue;
            }
            int gone = statueGone(200000 + HEADS.indexOf(h), head.pivot.x(), head.pivot.z(), h.body, MARBLE_STONES,
                    h.headWorld, head.vertexCount, 1000);
            Matrix4f standing = world;
            Matrix4f m = new Matrix4f(standing).translate((float) head.pivot.x(), (float) head.pivot.y(), (float) head.pivot.z())
                    .rotateY((float) (head.yaw + h.yaw)).rotateX((float) -h.pitch).scale((float) head.scale);
            RenderSystem.setShaderColor(lit, lit, lit, 1.0F);
            h.body.draw(gone, standing, event.getProjectionMatrix());
            if (gone == 0) {                                            // (her head goes with the top band)
                h.buffer.bind();
                h.buffer.drawWithShader(m, event.getProjectionMatrix(), RenderSystem.getShader());
            }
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
        // three layers at different depths (a dim one far back, the main one, a finer one in front), each billowing in
        // and out on its own, so the fire has depth and shifts against itself as you move
        fireWall(w, cam, t, 50, 50, 0.02, 0.0075, 0.71, new float[]{0.9F, 0.08F, 0.03F}, 0.5F, -10, 6);
        fireWall(w, cam, t, 34, 34, 0.03, 0.01, 0, new float[]{1.0F, 0.13F, 0.05F}, 0.95F, 0, 5);
        fireWall(w, cam, t, 13, 13, -0.015, 0.05, 0.37, new float[]{1.0F, 0.34F, 0.1F}, 0.6F, 4, 3);
        flares(w, cam, t);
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
        float door = FinaleOverlay.heavenClosed ? 0 : revealAt(GATE_X0, MID_Z);   // (dark once it has crumbled)
        glow(b, cam, right, up, doorX, doorY, MID_Z, 42, 1.0F, 0.9F, 0.7F, 0.30F * door);
        glow(b, cam, right, up, doorX, doorY, MID_Z, 13, 1.0F, 0.95F, 0.82F, 0.45F * door);
        glow(b, cam, right, up, doorX, doorY, MID_Z, 5, 1.0F, 1.0F, 0.95F, 0.6F * door);
        if (door > 0.5F) {
            rays(b, cam, t);
        }
        CRUMBLE_LIGHTS.removeIf(l -> now() - l[0] > CRUMBLE_LIGHT);    // (the lights over what's crumbling)
        for (double[] l : CRUMBLE_LIGHTS) {
            float fade = (float) (1 - (now() - l[0]) / CRUMBLE_LIGHT);
            glow(b, cam, right, up, l[1], l[2], l[3], l[4], 1.0F, 0.86F, 0.66F, 0.3F * fade);
        }
        for (Lamp lamp : LAMPS) {                                    // (the hanging lamps)
            if (lampFallen(lamp)) {
                continue;
            }
            float lit = revealAt(lamp.x(), lamp.z());
            if (lit > 0) {
                glow(b, cam, right, up, lamp.x(), LAMP_Y, lamp.z(), 2.2, 1.0F, lamp.hell() ? 0.6F : 0.88F, lamp.hell() ? 0.36F : 0.68F, 0.45F * lit);
            }
        }
        draw(b);

        RenderSystem.defaultBlendFunc();
        glassWall(cam);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    // Once the evil jack has popped, the heaven path and the path in are walled off where they leave the plaza
    // (Avolition.FINALE_WALLS): nothing shows until a player is right at one (HOLO_FULL blocks: full; gone by
    // HOLO_GONE), then a red hologram (after Detroit: Become Human's): a faint red haze and grid, a red plate with
    // "LIVE WITH YOUR ACTIONS" glowing on it, hazard stripes under it, flickering, the words glitching sideways now and
    // then.
    private static final double HOLO_FULL = 1.0, HOLO_GONE = 1.6;
    private static final String HOLO_WORDS = "LIVE WITH YOUR ACTIONS";

    private static void glassWall(Vec3 cam) {
        Minecraft mc = Minecraft.getInstance();
        if (!FinaleOverlay.wallUp || mc.player == null) {
            return;
        }
        Vec3 p = mc.player.position();
        double hx = net.ridez.horror.dimension.Avolition.HEAVEN_WALL_X, ez = net.ridez.horror.dimension.Avolition.ENTRY_WALL_Z;
        // the heaven path's: across z at x = hx, facing the plaza (+x); the path in's: across x at z = ez, facing it (-z)
        double dzH = Math.max(0, Math.max(SIDE_Z0 - 1 - p.z, p.z - SIDE_Z1 - 1));
        double spread = net.ridez.horror.dimension.Avolition.WALL_SPREAD;   // (the grid over the whole wall)
        hologram(cam, Math.sqrt((p.x - hx) * (p.x - hx) + dzH * dzH), true, hx + 0.02, SIDE_Z0 - spread, SIDE_Z1 + spread);
        double dxE = Math.max(0, Math.max(ENTRY_X0 - 1 - p.x, p.x - ENTRY_X1 - 1));
        hologram(cam, Math.sqrt((p.z - ez) * (p.z - ez) + dxE * dxE), false, ez - 0.02, ENTRY_X0 - spread, ENTRY_X1 + spread);
    }

    // One wall's hologram: on the plane at pAt (x when pAcrossZ, else z), from pFrom to pTo along it, the floor up.
    private static void hologram(Vec3 cam, double pDistance, boolean pAcrossZ, double pAt, double pFrom, double pTo) {
        float show = (float) Mth.clamp(1 - (pDistance - HOLO_FULL) / (HOLO_GONE - HOLO_FULL), 0, 1);
        if (show <= 0) {
            return;
        }
        double t = now();
        float flicker = (float) (0.85 + 0.15 * Math.sin(t * 37) * Math.sin(t * 11.3));
        show *= flicker;
        Minecraft mc = Minecraft.getInstance();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);   // (added light: a hologram)
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        double y0 = FLOOR, y1 = FLOOR + 6, mid = (pFrom + pTo) / 2;
        holoQuad(b, cam, pAcrossZ, pAt, pFrom, y0, pTo, y1, 0.9F, 0.1F, 0.08F, 0.05F * show);                 // the haze
        for (double u = Math.ceil(pFrom * 2) / 2; u <= pTo; u += 0.5) {                                           // the grid
            holoQuad(b, cam, pAcrossZ, pAt, u - 0.012, y0, u + 0.012, y1, 1.0F, 0.18F, 0.12F, 0.28F * show);
        }
        for (double y = y0 + 0.5; y < y1; y += 0.5) {
            holoQuad(b, cam, pAcrossZ, pAt, pFrom, y - 0.012, pTo, y + 0.012, 1.0F, 0.18F, 0.12F, 0.28F * show);
        }
        double plate = 2.3;                                                                                       // the plate
        holoQuad(b, cam, pAcrossZ, pAt, mid - plate, FLOOR + 2.1, mid + plate, FLOOR + 2.75, 0.85F, 0.12F, 0.08F, 0.35F * show);
        for (int k = 0; k < 14; k++) {                                                                            // hazard stripes
            double u = mid - plate + 0.15 + k * (2 * plate - 0.3) / 14;
            holoSlant(b, cam, pAcrossZ, pAt, u, FLOOR + 1.78, FLOOR + 1.98, 0.14, 1.0F, 0.35F, 0.15F, 0.6F * show);
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
        // the words, glowing, now and then jumping sideways
        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        double glitch = (Math.floor(t * 4) % 7 == 0) ? (Math.sin(t * 90) * 0.08) : 0;
        Matrix4f pose = new Matrix4f();
        if (pAcrossZ) {
            pose.translate((float) (pAt + 0.01 - cam.x), (float) (FLOOR + 2.55 - cam.y), (float) (mid + glitch - cam.z)).rotateY((float) Math.toRadians(90));
        } else {
            pose.translate((float) (mid + glitch - cam.x), (float) (FLOOR + 2.55 - cam.y), (float) (pAt - 0.01 - cam.z)).rotateY((float) Math.toRadians(180));
        }
        pose.scale(0.03F, -0.03F, 0.03F);
        int alpha = (int) (Mth.clamp(show, 0, 1) * 255);
        float w = mc.font.width(HOLO_WORDS);
        if (alpha > 26) {
            mc.font.drawInBatch(HOLO_WORDS, -w / 2 + 0.6F, 0.6F, ((alpha / 3) << 24) | 0xFF2A1A, false, pose, buffers,
                    net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, 0xF000F0);                                    // (its glow)
            mc.font.drawInBatch(HOLO_WORDS, -w / 2, 0, (alpha << 24) | 0xFF5A40, false, pose, buffers,
                    net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, 0xF000F0);
        }
        buffers.endBatch();
        RenderSystem.depthMask(true);
    }

    // A flat rectangle on the wall's plane, from (u0, y0) to (u1, y1).
    private static void holoQuad(BufferBuilder b, Vec3 cam, boolean pAcrossZ, double pAt, double u0, double y0, double u1, double y1,
                                 float r, float g, float bl, float a) {
        double[][] c = {{u0, y0}, {u0, y1}, {u1, y1}, {u1, y0}};
        for (double[] q : c) {
            double x = pAcrossZ ? pAt : q[0], z = pAcrossZ ? q[0] : pAt;
            b.addVertex((float) (x - cam.x), (float) (q[1] - cam.y), (float) (z - cam.z)).setColor(r, g, bl, a);
        }
    }

    // A slanted stripe (a hazard stripe), its foot at u, from y0 up to y1, leaning by pLean.
    private static void holoSlant(BufferBuilder b, Vec3 cam, boolean pAcrossZ, double pAt, double u, double y0, double y1, double pLean,
                                  float r, float g, float bl, float a) {
        double w = 0.08;
        double[][] c = {{u, y0}, {u + pLean, y1}, {u + pLean + w, y1}, {u + w, y0}};
        for (double[] q : c) {
            double x = pAcrossZ ? pAt : q[0], z = pAcrossZ ? q[0] : pAt;
            b.addVertex((float) (x - cam.x), (float) (q[1] - cam.y), (float) (z - cam.z)).setColor(r, g, bl, a);
        }
    }

    // The wall of fire, like the surface of the sun rather than flames, and red as fire: its texture granules and
    // threads of plasma, drawn in layers at different sizes (pScaleU blocks along a repeat, pScaleV up) drifting
    // different ways (pDriftU, pDriftV repeats a second), so it seethes evenly all over. It runs behind the gatehouse,
    // level with the archway, then on along the right side and curving back, breaking up into the dark at its ends in
    // ragged, slowly creeping patches; up and down it goes on and on, curving in towards the paths above and below
    // (WALL_BEND_IN), breaking up into the dark the same way far above and below.
    private static final double WALL_MIDDLE = FLOOR + 10, WALL_REACH = 540, WALL_BEND_IN = 0.0006;
    private static final double WALL_ROW = 10, WALL_COL = 7;
    private static final float[] WHITE = {1, 1, 1};
    private static float gridTime = -1;
    private static float[][] gridStrength;

    // One layer of the wall: its texture pScaleU by pScaleV blocks a tile, drifting; pDepth blocks in front of (or
    // behind) the wall's line, its surface billowing slowly in and out up to pRelief blocks, like something liquid.
    // (Each point of its grid is worked out once, then the quads between them are drawn.)
    private static void fireWall(BufferBuilder b, Vec3 cam, float t, double pScaleU, double pScaleV, double pDriftU, double pDriftV, double pPhase,
                                 float[] pColour, float pAlpha, double pDepth, double pRelief) {
        double span = AvolitionScene.WALL_S, row = WALL_ROW, col = WALL_COL;
        int rows = (int) Math.round(2 * WALL_REACH / row), cols = (int) Math.round(2 * span / col);
        if (gridTime != t || gridStrength == null) {                  // (where it breaks up: the same for every layer)
            gridTime = t;
            gridStrength = new float[cols + 1][];
            for (int i = 0; i <= cols; i++) {
                double s = -span + 2 * span * i / cols;
                double[] p = AvolitionScene.wallPoint(s);
                float lit = revealAt(p[0], p[1]);
                if (lit <= 0) {
                    continue;
                }
                gridStrength[i] = new float[rows + 1];
                for (int j = 0; j <= rows; j++) {
                    gridStrength[i][j] = wallColour(WALL_MIDDLE - WALL_REACH + j * row, s, t, WHITE, lit)[3];
                }
            }
        }
        float[][] px = new float[cols + 1][], pz = new float[cols + 1][], al = new float[cols + 1][];
        double[] us = new double[cols + 1];
        boolean[] on = new boolean[cols + 1];
        for (int i = 0; i <= cols; i++) {
            double s = -span + 2 * span * i / cols;
            on[i] = gridStrength[i] != null;
            us[i] = s / pScaleU + t * pDriftU + pPhase;
            if (!on[i]) {
                continue;
            }
            double[] p = AvolitionScene.wallPoint(s), n = AvolitionScene.wallInward(s);
            px[i] = new float[rows + 1];
            pz[i] = new float[rows + 1];
            al[i] = new float[rows + 1];
            for (int j = 0; j <= rows; j++) {
                double y = WALL_MIDDLE - WALL_REACH + j * row;
                float strength = gridStrength[i][j];
                double in = WALL_BEND_IN * (y - WALL_MIDDLE) * (y - WALL_MIDDLE) + pDepth
                        + (strength > 0.004F ? billow(s, y, t, pPhase, pRelief) : 0);
                px[i][j] = (float) (p[0] + n[0] * in - cam.x);
                pz[i][j] = (float) (p[1] + n[1] * in - cam.z);
                al[i][j] = strength * pAlpha;
            }
        }
        for (int i = 0; i < cols; i++) {
            if (!on[i] || !on[i + 1]) {
                continue;
            }
            for (int j = 0; j < rows; j++) {
                if (al[i][j] <= 0.004F && al[i][j + 1] <= 0.004F && al[i + 1][j + 1] <= 0.004F && al[i + 1][j] <= 0.004F) {
                    continue;
                }
                double ya = WALL_MIDDLE - WALL_REACH + j * row, yb = ya + row;
                float va = (float) (-yb / pScaleV + t * pDriftV), vb = (float) (-ya / pScaleV + t * pDriftV);
                float fa = (float) (ya - cam.y), fb = (float) (yb - cam.y);
                b.addVertex(px[i][j], fa, pz[i][j]).setUv((float) us[i], vb).setColor(pColour[0], pColour[1], pColour[2], al[i][j]);
                b.addVertex(px[i][j + 1], fb, pz[i][j + 1]).setUv((float) us[i], va).setColor(pColour[0], pColour[1], pColour[2], al[i][j + 1]);
                b.addVertex(px[i + 1][j + 1], fb, pz[i + 1][j + 1]).setUv((float) us[i + 1], va).setColor(pColour[0], pColour[1], pColour[2], al[i + 1][j + 1]);
                b.addVertex(px[i + 1][j], fa, pz[i + 1][j]).setUv((float) us[i + 1], vb).setColor(pColour[0], pColour[1], pColour[2], al[i + 1][j]);
            }
        }
    }

    // Solar flares: now and then, somewhere on the wall, a loop of brighter fire erupts out of it, arcs over and falls
    // back, like the sun's prominences: FLARES of them, each on its own cycle, every time somewhere new (its place,
    // size and shape from a hash of its cycle), growing out, lifting away and fading over FLARE_LIFE seconds.
    private static final int FLARES = 10;
    private static final double GATE_CLEAR = 40;                    // (no flare within this far along of the portal)
    private static final double FLARE_LIFE = 5.0;

    private static void flares(BufferBuilder b, Vec3 cam, float t) {
        for (int c = 0; c < FLARES; c++) {
            double period = 7 + 2.3 * c, local = t + c * 3.1;
            int cycle = (int) Math.floor(local / period);
            double age = local - cycle * period;
            if (age > FLARE_LIFE) {
                continue;
            }
            double phase = age / FLARE_LIFE;
            double s0 = (hash(c, cycle, 1) * 2 - 1) * AvolitionScene.WALL_STRAIGHT * 0.9;
            double y0 = WALL_MIDDLE + (hash(c, cycle, 2) * 2 - 1) * 110;
            double span = 30 + 60 * hash(c, cycle, 3), height = span * (0.45 + 0.35 * hash(c, cycle, 4));
            if (s0 < GATE_CLEAR && s0 + span > -GATE_CLEAR) {
                continue;                                               // (never through the gatehouse)
            }
            double width = 3 + 4 * hash(c, cycle, 5), lean = (hash(c, cycle, 6) - 0.5) * 0.8;
            double[] start = AvolitionScene.wallPoint(s0);
            float lit = revealAt(start[0], start[1]);
            if (lit <= 0) {
                continue;
            }
            double grow = Math.min(1, phase / 0.3), fade = Math.pow(1 - phase, 1.5) * Math.min(1, phase / 0.08);
            double lift = 1 + phase * 0.6;
            int seg = 28;
            double[][] pts = new double[seg + 1][];
            for (int k = 0; k <= seg; k++) {
                double u = (double) k / seg, arc = Math.sin(Math.PI * u);
                double s = s0 + span * u;
                double[] p = AvolitionScene.wallPoint(s), n = AvolitionScene.wallInward(s);
                double y = y0;
                double out = height * arc * grow * lift;
                double in = WALL_BEND_IN * (y - WALL_MIDDLE) * (y - WALL_MIDDLE) + out;
                pts[k] = new double[]{p[0] + n[0] * in, y + out * lean + height * 0.25 * arc * grow, p[1] + n[1] * in};
            }
            float a = (float) (0.9 * fade * lit);
            for (int k = 0; k < seg; k++) {
                double[] p0 = pts[k], p1 = pts[k + 1];
                double tx = p1[0] - p0[0], ty = p1[1] - p0[1], tz = p1[2] - p0[2];
                double cx = cam.x - p0[0], cy = cam.y - p0[1], cz = cam.z - p0[2];
                double wx = ty * cz - tz * cy, wy = tz * cx - tx * cz, wz = tx * cy - ty * cx;   // (across the loop, facing you)
                double wl = Math.sqrt(wx * wx + wy * wy + wz * wz);
                if (wl < 1e-6) {
                    continue;
                }
                double thin = Math.sin(Math.PI * (k + 0.5) / seg) * 0.6 + 0.4;   // (thinner at its feet)
                double hw = width * thin / 2 / wl;
                wx *= hw;
                wy *= hw;
                wz *= hw;
                float u0 = (float) (k * span / seg / 13 + t * 0.12), u1 = (float) ((k + 1) * span / seg / 13 + t * 0.12);
                // two strips, bright along the middle, fading to nothing at both edges
                for (int side = -1; side <= 1; side += 2) {
                    flareVertex(b, cam, p0, 0, 0, 0, u0, 0.5F, a);
                    flareVertex(b, cam, p0, side * wx, side * wy, side * wz, u0, side < 0 ? 0.0F : 1.0F, 0);
                    flareVertex(b, cam, p1, side * wx, side * wy, side * wz, u1, side < 0 ? 0.0F : 1.0F, 0);
                    flareVertex(b, cam, p1, 0, 0, 0, u1, 0.5F, a);
                }
            }
        }
    }

    private static void flareVertex(BufferBuilder b, Vec3 cam, double[] p, double dx, double dy, double dz, float u, float v, float a) {
        b.addVertex((float) (p[0] + dx - cam.x), (float) (p[1] + dy - cam.y), (float) (p[2] + dz - cam.z)).setUv(u, v)
                .setColor(1.0F, 0.6F, 0.2F, a);
    }

    private static double hash(int a, int b, int c) {
        double x = Math.sin(a * 127.1 + b * 311.7 + c * 74.7) * 43758.5453;
        return x - Math.floor(x);
    }

    // How far the wall bulges out (or sinks back) at s along it, height y: slow swells, rolling.
    private static double billow(double s, double y, float t, double pPhase, double pRelief) {
        return pRelief * (2 * AvolitionScene.noise(s / 30 + t * 0.025 + pPhase * 13, y / 26 - t * 0.035 + pPhase * 7) - 1);
    }

    // The wall's strength at height y, s along it: full through the middle, breaking into ragged patches towards its
    // ends (creeping slowly), fading away far above and below. The colour is even all over.
    private static float[] wallColour(double y, double s, float t, float[] colour, float alpha) {
        double along = Math.max(0, Math.min(1, (Math.abs(s) / AvolitionScene.WALL_S - 0.6) / 0.4));   // (towards its ends)
        double updown = Math.max(0, Math.min(1, (Math.abs(y - WALL_MIDDLE) - 180) / (WALL_REACH - 200)));  // (towards top and bottom)
        double edge = Math.max(along, updown);
        double n = 0.6 * AvolitionScene.noise(s / 14 + t * 0.04, y / 16 - t * 0.08) + 0.4 * AvolitionScene.noise(s / 5 + 40, y / 6 - t * 0.14);
        double patch = Math.max(0, Math.min(1, (n + 0.55 - 1.65 * edge) * 3));
        return new float[]{colour[0], colour[1], colour[2], (float) (alpha * patch * (1 - updown * updown))};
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
        if (revealStart < 0 && buffer != null && mc.screen == null) {   // (once ready, and the loading screen's gone)
            revealStart = skipReveal ? now() - 1000 : now();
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
