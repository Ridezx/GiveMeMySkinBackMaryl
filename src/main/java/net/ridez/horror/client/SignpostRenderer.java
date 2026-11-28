package net.ridez.horror.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.block.entity.SignpostBlockEntity;

// A signpost, after the user's photo of an old footpath sign: a square post of weathered wood and one arm with a
// pointed end, turned towards the nearest village, "VILLAGE" and how far it is (to the nearest 10 blocks) carved on
// both faces. Until the village is known (or if there's none in reach) the arm points nowhere in particular, blank.
// Texture: textures/block/signpost.png (art/tools/signpost_texture.py), its grain running along u.
public class SignpostRenderer implements BlockEntityRenderer<SignpostBlockEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/block/signpost.png");
    private static final float POST = 0.16F, POST_TOP = 2.9F;                        // (half its width; its height)
    private static final float ARM_Y = 2.3F, ARM_HALF = 0.19F, ARM_THICK = 0.055F;  // (its middle's height, half its height and thickness)
    private static final float ARM_BACK = -0.28F, ARM_BODY = 1.5F, ARM_TIP = 1.75F;   // (along it from the post's middle)
    private static final float TEXT_SCALE = 0.016F;
    private static final int CARVED = 0xFF2C2418;
    private final Font font;

    public SignpostRenderer(BlockEntityRendererProvider.Context pContext) {
        this.font = pContext.getFont();
    }

    @Override
    public void render(SignpostBlockEntity pPost, float pPartialTick, PoseStack pPoseStack, MultiBufferSource pBuffer, int pLight, int pOverlay) {
        VertexConsumer vc = pBuffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        BlockPos pos = pPost.getBlockPos();
        BlockPos target = pPost.target();
        double angle;
        String text = null;
        if (target != null) {
            double dx = target.getX() + 0.5 - (pos.getX() + 0.5), dz = target.getZ() + 0.5 - (pos.getZ() + 0.5);
            angle = Math.atan2(dz, dx);
            text = "VILLAGE " + Math.round(Math.sqrt(dx * dx + dz * dz) / 10.0) * 10;
        } else {
            angle = (pos.hashCode() & 1023) / 1023.0 * Math.PI * 2;
        }
        pPoseStack.pushPose();
        pPoseStack.translate(0.5, 0, 0.5);
        PoseStack.Pose pose = pPoseStack.last();
        // the post: its four sides (the grain running up it) and its top
        float h = POST, t = POST_TOP;
        side(vc, pose, pLight, -h, h, -h, h, t);
        top(vc, pose, pLight, -h, -h, h, h, t);
        // the arm, turned to the village (built along +x)
        pPoseStack.mulPose(Axis.YP.rotation((float) -angle));
        pose = pPoseStack.last();
        float y0 = ARM_Y - ARM_HALF, y1 = ARM_Y + ARM_HALF, b = ARM_BACK, e = ARM_BODY, tip = ARM_TIP;
        for (float z : new float[]{ARM_THICK, -ARM_THICK}) {                         // its two faces
            float nz = Math.signum(z);
            quad(vc, pose, pLight, 0, 0, nz, b, y0, z, e, y0, z, e, y1, z, b, y1, z, 0.0F, 0.55F, 0.62F, 0.7F);
            quad(vc, pose, pLight, 0, 0, nz, e, y0, z, tip, ARM_Y, z, tip, ARM_Y, z, e, y1, z, 0.62F, 0.55F, 0.72F, 0.7F);
        }
        float c = ARM_THICK;
        quad(vc, pose, pLight, 0, 1, 0, b, y1, -c, e, y1, -c, e, y1, c, b, y1, c, 0.0F, 0.72F, 0.62F, 0.75F);   // top edge
        quad(vc, pose, pLight, 0, -1, 0, b, y0, -c, e, y0, -c, e, y0, c, b, y0, c, 0.0F, 0.75F, 0.62F, 0.78F);  // bottom edge
        quad(vc, pose, pLight, -1, 0, 0, b, y0, -c, b, y1, -c, b, y1, c, b, y0, c, 0.0F, 0.8F, 0.1F, 0.83F);    // its back end
        quad(vc, pose, pLight, 0.6F, 0.8F, 0, e, y1, -c, tip, ARM_Y, -c, tip, ARM_Y, c, e, y1, c, 0.62F, 0.72F, 0.72F, 0.75F);
        quad(vc, pose, pLight, 0.6F, -0.8F, 0, e, y0, -c, tip, ARM_Y, -c, tip, ARM_Y, c, e, y0, c, 0.62F, 0.75F, 0.72F, 0.78F);
        // the carving, on both faces
        if (text != null) {
            float width = this.font.width(text);
            float from = POST + 0.05F, to = ARM_BODY - 0.03F;           // (clear of the post, which the arm passes through)
            float scale = Math.min(TEXT_SCALE, (to - from) / width);
            for (int face = 0; face < 2; face++) {
                pPoseStack.pushPose();
                pPoseStack.translate((from + to) / 2, ARM_Y, 0);
                if (face == 1) {                                        // (the other face, read from that side)
                    pPoseStack.mulPose(Axis.YP.rotation((float) Math.PI));
                }
                pPoseStack.translate(0, 0, ARM_THICK + 0.002);
                pPoseStack.scale(scale, -scale, scale);
                this.font.drawInBatch(text, -width / 2, -this.font.lineHeight / 2.0F + 0.5F, CARVED, false, pPoseStack.last().pose(), pBuffer,
                        Font.DisplayMode.POLYGON_OFFSET, 0, pLight);
                pPoseStack.popPose();
            }
        }
        pPoseStack.popPose();
    }

    // The post's four sides, from x0..x1, z0..z1, the ground to pTop (u up the post: the grain runs up it).
    private static void side(VertexConsumer vc, PoseStack.Pose pose, int light, float x0, float x1, float z0, float z1, float top) {
        float u1 = top * 0.45F, v1 = 0.12F;
        quad(vc, pose, light, 0, 0, -1, x0, 0, z0, x0, top, z0, x1, top, z0, x1, 0, z0, 0.0F, 0.0F, u1, v1);
        quad(vc, pose, light, 1, 0, 0, x1, 0, z0, x1, top, z0, x1, top, z1, x1, 0, z1, 0.0F, 0.13F, u1, 0.13F + v1);
        quad(vc, pose, light, 0, 0, 1, x1, 0, z1, x1, top, z1, x0, top, z1, x0, 0, z1, 0.0F, 0.26F, u1, 0.26F + v1);
        quad(vc, pose, light, -1, 0, 0, x0, 0, z1, x0, top, z1, x0, top, z0, x0, 0, z0, 0.0F, 0.39F, u1, 0.39F + v1);
    }

    private static void top(VertexConsumer vc, PoseStack.Pose pose, int light, float x0, float z0, float x1, float z1, float y) {
        quad(vc, pose, light, 0, 1, 0, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, 0.9F, 0.0F, 1.0F, 0.12F);
    }

    // A four-cornered face (a, b, c, d in order) facing n, the texture from (u0, v0) at a to (u1, v1) at c.
    private static void quad(VertexConsumer vc, PoseStack.Pose pose, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float u0, float v0, float u1, float v1) {
        vertex(vc, pose, light, nx, ny, nz, ax, ay, az, u0, v0);
        vertex(vc, pose, light, nx, ny, nz, bx, by, bz, u1, v0);
        vertex(vc, pose, light, nx, ny, nz, cx, cy, cz, u1, v1);
        vertex(vc, pose, light, nx, ny, nz, dx, dy, dz, u0, v1);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, int light, float nx, float ny, float nz,
                               float x, float y, float z, float u, float v) {
        vc.addVertex(pose, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
