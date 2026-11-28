package net.ridez.horror.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.block.custom.BusBlock;
import net.ridez.horror.block.entity.BusBlockEntity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Draws an abandoned bus (BusBlock) as a model of coloured boxes, built in code once per kind: a yellow school bus with
// its engine hood, a white and blue city bus, a red double-decker. Every window is broken out, so the dead
// Skinwalkers inside (DeadSkinwalkerEntity) can be seen; the paint is grimy and patched with rust.
// The model's own frame: the bus is 5 blocks wide (x 0..5, its sides at 0.3 and 4.7), its front at z = 0 and running
// back along +z, y up from the ground; the bus block is the middle of the front row (x 2..3, z 0..1). The doors are on
// the right (+x). The walls the player bumps into are BusPiece's invisible bus_hull blocks, laid out to match.
public class BusRenderer implements BlockEntityRenderer<BusBlockEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/entity/bus.png");
    private static final Map<BusBlock.Variant, List<float[]>> MODELS = new EnumMap<>(BusBlock.Variant.class);
    private static final float LEFT = 0.3F, RIGHT = 4.7F, WALL = 0.1F;
    // The body rides a block up, on its wheels (BusPiece lays the floor's hull blocks a block up to match); the model's
    // y 0 is drawn there, and the wheels and the underframe reach down to the ground.
    private static final float RIDE = 1.0F;
    private static final int BLACK = 0x1B1B1B, CHROME = 0x9C9C9C, FLOOR = 0x3B3833, RUST = 0x6E3A1C, LAMP = 0xE8E2C0;

    public BusRenderer(BlockEntityRendererProvider.Context pContext) {
    }

    @Override
    public void render(BusBlockEntity pBus, float pPartialTick, PoseStack pPose, MultiBufferSource pBuffers, int pLight, int pOverlay) {
        BlockState state = pBus.getBlockState();
        if (!state.hasProperty(BusBlock.VARIANT)) {
            return;
        }
        Direction facing = state.getValue(BusBlock.FACING);
        List<float[]> model = MODELS.computeIfAbsent(state.getValue(BusBlock.VARIANT), BusRenderer::build);
        pPose.pushPose();
        pPose.translate(0.5, 0.0, 0.5);
        pPose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        pPose.translate(-2.5, RIDE, -0.5);
        VertexConsumer out = pBuffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose last = pPose.last();
        for (float[] b : model) {
            box(out, last, b, pLight, pOverlay);
        }
        pPose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(BusBlockEntity pBus) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 160;
    }

    // ---------------------------------------------------------------- drawing a box (all six faces, lit by their normals)
    private static void box(VertexConsumer pOut, PoseStack.Pose pPose, float[] b, int pLight, int pOverlay) {
        float x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];
        int rgb = (int) b[6], r = rgb >> 16 & 255, g = rgb >> 8 & 255, bl = rgb & 255;
        quad(pOut, pPose, r, g, bl, pLight, pOverlay, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        quad(pOut, pPose, r, g, bl, pLight, pOverlay, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(pOut, pPose, r, g, bl, pLight, pOverlay, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(pOut, pPose, r, g, bl, pLight, pOverlay, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        quad(pOut, pPose, r, g, bl, pLight, pOverlay, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        quad(pOut, pPose, r, g, bl, pLight, pOverlay, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static void quad(VertexConsumer pOut, PoseStack.Pose pPose, int r, int g, int b, int pLight, int pOverlay,
                             float nx, float ny, float nz, float... v) {
        float[][] uv = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
        for (int i = 0; i < 4; i++) {
            pOut.addVertex(pPose, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).setColor(r, g, b, 255).setUv(uv[i][0], uv[i][1])
                    .setOverlay(pOverlay).setLight(pLight).setNormal(pPose, nx, ny, nz);
        }
    }

    // ---------------------------------------------------------------- the models
    private static List<float[]> build(BusBlock.Variant pVariant) {
        Model m = new Model(pVariant.ordinal() * 7919L + 13);
        switch (pVariant) {
            case SCHOOL -> school(m);
            case CITY -> city(m);
            default -> doubleDecker(m);
        }
        return m.boxes;
    }

    private static void school(Model m) {
        int yellow = 0xE8A812, roof = 0xDCD6C4, seat = 0x2E5A3A, red = 0xA82A1E;
        // the engine hood out in front, its grille, bumper and lamps
        m.box(0.9F, 0.4F, 0.0F, 4.1F, 1.85F, 1.8F, yellow);
        m.box(1.4F, 0.55F, -0.04F, 3.6F, 1.6F, 0.0F, BLACK);
        m.box(0.6F, 0.3F, -0.15F, 4.4F, 0.6F, 0.1F, BLACK);
        m.box(0.95F, 1.2F, -0.03F, 1.35F, 1.5F, 0.0F, LAMP);
        m.box(3.65F, 1.2F, -0.03F, 4.05F, 1.5F, 0.0F, LAMP);
        // the body: windows down both sides, the door by the driver, the windscreen, the emergency door at the back
        m.sides(1.8F, 13.9F, 0.4F, 1.75F, 2.75F, 3.15F, m.windows(4.2F, 13.3F, 1.2F, 0.95F), new float[][]{{2.0F, 4.0F}}, yellow);
        m.end(1.8F, 0.4F, 3.15F, 1.95F, 2.85F, yellow);
        m.end(13.8F, 0.4F, 3.15F, 1.85F, 2.75F, yellow);
        m.box(LEFT, 3.15F, 1.8F, RIGHT, 3.25F, 13.9F, roof);
        m.box(0.6F, 0.3F, 13.85F, 4.4F, 0.6F, 14.05F, BLACK);
        for (float y : new float[]{1.0F, 1.4F}) {                     // (the black rub rails)
            m.box(LEFT - 0.04F, y, 1.8F, LEFT, y + 0.06F, 13.9F, BLACK);
            m.box(RIGHT, y, 3.0F, RIGHT + 0.04F, y + 0.06F, 13.9F, BLACK);
        }
        m.box(LEFT - 0.1F, 1.6F, 2.4F, LEFT - 0.02F, 2.2F, 2.9F, red);   // (the stop arm)
        for (float[] p : new float[][]{{0.5F, 1.9F, 0xE0A020}, {4.2F, 1.9F, 0xE0A020}, {0.5F, 13.5F, red}, {4.2F, 13.5F, red}}) {
            m.box(p[0], 3.25F, p[1], p[0] + 0.3F, 3.35F, p[1] + 0.25F, (int) p[2]);
        }
        m.floor(1.8F, 13.8F);
        m.seats(3.3F, 13.0F, 1.0F, 0.45F, seat);
        m.wheels(0.6F, 10.6F);
        m.rust(1.8F, 13.9F, 0.45F, 1.7F, 9);
    }

    private static void city(Model m) {
        int white = 0xD6D4CC, blue = 0x23498F, seat = 0x2B4A7A, amber = 0xF0A030;
        m.sides(0.0F, 14.0F, 0.35F, 1.2F, 2.75F, 3.15F, m.windows(3.2F, 13.4F, 1.4F, 1.25F), new float[][]{{1.0F, 3.0F}, {6.0F, 8.0F}}, white);
        m.end(0.0F, 0.35F, 3.15F, 0.95F, 2.7F, white);
        m.end(13.9F, 0.35F, 3.15F, 1.6F, 2.6F, white);
        m.box(LEFT, 3.15F, 0.0F, RIGHT, 3.25F, 14.0F, white);
        m.box(1.2F, 3.25F, 5.0F, 3.8F, 3.6F, 8.5F, 0xB8B8B4);           // (the air conditioning on the roof)
        m.box(LEFT - 0.04F, 0.35F, 0.0F, LEFT, 0.95F, 14.0F, blue);     // (the blue skirt and a stripe)
        for (float[] s : new float[][]{{0.0F, 1.0F}, {3.0F, 6.0F}, {8.0F, 14.0F}}) {
            m.box(RIGHT, 0.35F, s[0], RIGHT + 0.04F, 0.95F, s[1], blue);
        }
        m.box(LEFT - 0.04F, 2.8F, 0.0F, LEFT, 2.9F, 14.0F, blue);
        m.box(RIGHT, 2.8F, 0.0F, RIGHT + 0.04F, 2.9F, 14.0F, blue);
        m.box(0.7F, 2.75F, -0.03F, 4.3F, 3.08F, 0.0F, BLACK);           // (the destination sign, still lit up dimly)
        m.box(1.2F, 2.85F, -0.05F, 3.8F, 2.98F, -0.03F, amber);
        m.box(0.5F, 0.25F, -0.12F, 4.5F, 0.55F, 0.05F, BLACK);
        m.box(0.5F, 0.25F, 13.95F, 4.5F, 0.55F, 14.12F, BLACK);
        m.box(0.6F, 0.6F, -0.04F, 1.0F, 0.85F, 0.0F, LAMP);
        m.box(4.0F, 0.6F, -0.04F, 4.4F, 0.85F, 0.0F, LAMP);
        m.floor(0.0F, 13.9F);
        m.seats(2.2F, 13.0F, 1.1F, 0.4F, seat);
        m.wheels(1.9F, 10.4F);
        m.rust(0.0F, 14.0F, 0.4F, 1.15F, 7);
    }

    private static void doubleDecker(Model m) {
        int red = 0xA01C18, cream = 0xE4D8BA, seat = 0x6A1E2A;
        // the lower deck (the open platform at the back right), the cream band, the upper deck
        m.sides(0.0F, 12.0F, 0.35F, 1.3F, 2.9F, 3.5F, m.windows(1.6F, 10.6F, 1.25F, 1.05F), new float[][]{{10.8F, 12.0F}}, red);
        m.sides(0.0F, 12.0F, 3.5F, 4.4F, 5.6F, 6.0F, m.windows(0.4F, 11.6F, 1.25F, 1.05F), new float[0][], red);
        m.box(LEFT - 0.04F, 3.45F, 0.0F, LEFT, 3.85F, 12.0F, cream);
        m.box(RIGHT, 3.45F, 0.0F, RIGHT + 0.04F, 3.85F, 12.0F, cream);
        m.end(0.0F, 0.35F, 3.5F, 1.2F, 2.85F, red);
        m.end(0.0F, 3.5F, 6.0F, 4.4F, 5.6F, red);
        m.box(LEFT, 0.35F, 11.9F, 3.0F, 3.5F, 12.0F, red);              // (the back: open at the platform)
        m.end(11.9F, 3.5F, 6.0F, 4.4F, 5.4F, red);
        m.box(LEFT, 6.0F, 0.0F, RIGHT, 6.1F, 12.0F, red);
        m.box(1.0F, 3.55F, -0.03F, 4.0F, 3.85F, 0.0F, BLACK);           // (the destination blind)
        m.box(1.4F, 3.63F, -0.05F, 3.6F, 3.77F, -0.03F, cream);
        m.box(0.5F, 0.25F, -0.12F, 4.5F, 0.55F, 0.05F, BLACK);
        m.box(0.6F, 0.7F, -0.04F, 1.0F, 1.0F, 0.0F, LAMP);
        m.box(4.0F, 0.7F, -0.04F, 4.4F, 1.0F, 0.0F, LAMP);
        m.box(4.45F, 0.35F, 11.4F, 4.52F, 3.5F, 11.47F, 0xE0E0E0);      // (the platform's pole)
        // the upper deck's floor, open over the stairs at the back left; the stairs
        m.box(0.4F, 3.9F, 0.0F, 1.0F, 4.0F, 12.0F, FLOOR);
        m.box(2.0F, 3.9F, 0.0F, 4.6F, 4.0F, 12.0F, FLOOR);
        m.box(1.0F, 3.9F, 0.0F, 2.0F, 4.0F, 8.0F, FLOOR);
        m.box(1.0F, 3.9F, 11.0F, 2.0F, 4.0F, 12.0F, FLOOR);
        m.box(1.0F, 0.0F, 10.0F, 2.0F, 1.0F, 11.0F, FLOOR);
        m.box(1.0F, 0.0F, 9.0F, 2.0F, 2.0F, 10.0F, FLOOR);
        m.box(1.0F, 0.0F, 8.0F, 2.0F, 3.0F, 9.0F, FLOOR);
        m.floor(0.0F, 11.9F);
        m.seats(1.5F, 7.5F, 1.0F, 0.4F, seat);
        m.seatsRight(7.5F, 10.5F, 1.0F, 0.4F, seat);
        m.seats(0.8F, 7.5F, 1.0F, 4.0F, seat);
        m.seatsRight(7.5F, 11.2F, 1.0F, 4.0F, seat);
        m.wheels(1.4F, 8.8F);
        m.rust(0.0F, 12.0F, 0.4F, 1.25F, 7);
        m.rust(0.0F, 12.0F, 3.9F, 4.35F, 4);
    }

    // A bus model being built: boxes of {x0, y0, z0, x1, y1, z1, colour}, each a little grimier or cleaner than the last.
    private static final class Model {
        final List<float[]> boxes = new ArrayList<>();
        final Random random;

        Model(long pSeed) {
            this.random = new Random(pSeed);
        }

        void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
            float grime = 0.8F + this.random.nextFloat() * 0.2F;
            int r = (int) ((rgb >> 16 & 255) * grime), g = (int) ((rgb >> 8 & 255) * grime), b = (int) ((rgb & 255) * grime);
            this.boxes.add(new float[]{x0, y0, z0, x1, y1, z1, r << 16 | g << 8 | b});
        }

        // window openings from z0, one every pPitch blocks, each pWidth wide, while they fit before z1
        float[][] windows(float z0, float z1, float pPitch, float pWidth) {
            List<float[]> w = new ArrayList<>();
            for (float z = z0; z + pWidth <= z1; z += pPitch) w.add(new float[]{z, z + pWidth});
            return w.toArray(new float[0][]);
        }

        // Both sides from z0 to z1: the panel from yb to the windows' bottom wb, the pillars between the windows up to wt,
        // the panel above to yt. Doors (on the right) are open from yb to wt.
        void sides(float z0, float z1, float yb, float wb, float wt, float yt, float[][] pWindows, float[][] pDoors, int rgb) {
            for (int side = 0; side < 2; side++) {
                float x0 = side == 0 ? LEFT : RIGHT - WALL, x1 = x0 + WALL;
                float[][] doors = side == 1 ? pDoors : new float[0][];
                float bottom = yb < 1.0F ? -0.2F : yb;                     // (the skirt reaches down past the floor: no gap)
                for (float[] s : spans(z0, z1, doors)) this.box(x0, bottom, s[0], x1, wb, s[1], rgb);
                float[][] gaps = concat(pWindows, doors);
                for (float[] s : spans(z0, z1, gaps)) this.box(x0, wb, s[0], x1, wt, s[1], rgb);
                this.box(x0, wt, z0, x1, yt, z1, rgb);
                for (float[] d : doors) {                                 // (the door's frame, its folding leaves hanging open)
                    this.box(x0 - 0.02F, yb, d[0], x1 + 0.02F, wt, d[0] + 0.06F, BLACK);
                    this.box(x0 - 0.02F, yb, d[1] - 0.06F, x1 + 0.02F, wt, d[1], BLACK);
                    this.box(x0 - 0.35F, yb + 0.1F, d[1] - 0.1F, x0 - 0.3F, wt - 0.1F, d[1] - 0.05F, CHROME);
                }
            }
        }

        // a front or back wall at z: solid but for a window from wy0 to wy1 (split by a post down the middle)
        void end(float z, float yb, float yt, float wy0, float wy1, int rgb) {
            float z1 = z + WALL;
            this.box(LEFT, yb < 1.0F ? -0.2F : yb, z, RIGHT, wy0, z1, rgb);
            this.box(LEFT, wy1, z, RIGHT, yt, z1, rgb);
            this.box(LEFT, wy0, z, LEFT + 0.3F, wy1, z1, rgb);
            this.box(RIGHT - 0.3F, wy0, z, RIGHT, wy1, z1, rgb);
            this.box(2.45F, wy0, z, 2.55F, wy1, z1, rgb);
        }

        void floor(float z0, float z1) {
            this.box(LEFT + WALL, 0.0F, z0, RIGHT - WALL, 0.06F, z1, FLOOR);
        }

        // rows of seats both sides of the aisle, on a floor at y
        void seats(float z0, float z1, float pPitch, float y, int rgb) {
            for (float z = z0; z + 0.6F <= z1; z += pPitch) {
                this.seat(0.45F, 1.6F, z, y, rgb);
                this.seat(3.4F, 4.55F, z, y, rgb);
            }
        }

        void seatsRight(float z0, float z1, float pPitch, float y, int rgb) {
            for (float z = z0; z + 0.6F <= z1; z += pPitch) this.seat(3.4F, 4.55F, z, y, rgb);
        }

        private void seat(float x0, float x1, float z, float y, int rgb) {
            this.box(x0, y + 0.05F, z + 0.1F, x1, y + 0.45F, z + 0.5F, CHROME);
            this.box(x0, y + 0.45F, z, x1, y + 0.7F, z + 0.55F, rgb);
            this.box(x0, y + 0.7F, z + 0.45F, x1, y + 1.5F, z + 0.6F, rgb);
        }

        // the wheels down to the ground (y -RIDE), and the dark underframe between them
        void wheels(float... pZ) {
            for (float z : pZ) {
                this.box(0.15F, -RIDE, z - 0.1F, 0.45F, 0.3F, z + 1.2F, BLACK);
                this.box(4.55F, -RIDE, z - 0.1F, 4.85F, 0.3F, z + 1.2F, BLACK);
                this.box(0.1F, -0.55F, z + 0.35F, 0.15F, -0.15F, z + 0.75F, CHROME);
                this.box(4.85F, -0.55F, z + 0.35F, 4.9F, -0.15F, z + 0.75F, CHROME);
            }
            this.box(0.7F, -0.55F, pZ[0], 4.3F, 0.3F, pZ[pZ.length - 1] + 1.0F, BLACK);
        }

        // patches of rust on the lower panels, both sides
        void rust(float z0, float z1, float y0, float y1, int pCount) {
            for (int i = 0; i < pCount; i++) {
                float z = z0 + this.random.nextFloat() * (z1 - z0 - 0.8F), y = y0 + this.random.nextFloat() * (y1 - y0 - 0.3F);
                float w = 0.3F + this.random.nextFloat() * 0.6F, h = 0.15F + this.random.nextFloat() * 0.25F;
                if (this.random.nextBoolean()) this.box(LEFT - 0.02F, y, z, LEFT, y + h, z + w, RUST);
                else this.box(RIGHT, y, z, RIGHT + 0.02F, y + h, z + w, RUST);
            }
        }

        // the stretches of z0..z1 not in any of the gaps
        private static List<float[]> spans(float z0, float z1, float[][] pGaps) {
            List<float[]> out = new ArrayList<>();
            float[][] gaps = pGaps.clone();
            java.util.Arrays.sort(gaps, (a, b) -> Float.compare(a[0], b[0]));
            float at = z0;
            for (float[] g : gaps) {
                if (g[0] > at) out.add(new float[]{at, Math.min(g[0], z1)});
                at = Math.max(at, g[1]);
            }
            if (at < z1) out.add(new float[]{at, z1});
            return out;
        }

        private static float[][] concat(float[][] a, float[][] b) {
            float[][] out = new float[a.length + b.length][];
            System.arraycopy(a, 0, out, 0, a.length);
            System.arraycopy(b, 0, out, a.length, b.length);
            return out;
        }
    }
}
