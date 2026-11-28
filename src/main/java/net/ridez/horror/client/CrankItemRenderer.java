package net.ridez.horror.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.ridez.horror.HorrorMod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

// The Crank (the mod's jack-in-the-box) in 3D, wherever it's drawn (the hand, the ground, its stand in Avolition):
// a red box with yellow spots on a dark red foot, a blue lid with a knob, and a crank on its left side (axle, arm,
// handle), textured from textures/item/crank_box.png (art/tools/crank_model.py). Held in the right hand while it's
// being wound (CrankState, from CrankScreen): its crank turns, the player's own left arm reaches across and turns it;
// when the jack pops the lid flies open on its hinge and the jack comes up on a spring of coils, his face
// (textures/gui/jack/jack_happy.png or jack_evil.png) on all four sides of his head: the happy one bouncing and
// settling, the evil one shooting up and swelling towards you. Built in 16ths of a block, the box's middle at 8, 8.
public class CrankItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation BOX = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/item/crank_box.png");
    private static final ResourceLocation HAPPY = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/gui/jack/jack_happy.png");
    private static final ResourceLocation EVIL = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/gui/jack/jack_evil.png");
    private static final float AXLE_Y = 4.5F, AXLE_Z = 8.0F, HANDLE_R = 2.0F;
    private static CrankItemRenderer instance;

    private CrankItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static CrankItemRenderer get() {
        if (instance == null) {
            instance = new CrankItemRenderer();
        }
        return instance;
    }

    @Override
    public void renderByItem(ItemStack pStack, ItemDisplayContext pContext, PoseStack pPose, MultiBufferSource pBuffers, int pLight, int pOverlay) {
        boolean winding = pContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && CrankState.active;
        double since = winding ? CrankState.sincePop() : -1;
        float angle = winding ? (float) CrankState.angle : 0.0F;
        VertexConsumer vc = pBuffers.getBuffer(RenderType.entityCutout(BOX));
        PoseStack.Pose pose = pPose.last();
        // the box and its foot
        cube(vc, pose, pLight, 4, 1, 4, 12, 8, 12, new float[]{0, 0, 8, 7}, new float[]{0, 9, 8, 10}, new float[]{0, 9, 8, 10});
        cube(vc, pose, pLight, 3.5F, 0, 3.5F, 12.5F, 1, 12.5F, new float[]{0, 9, 9, 10}, new float[]{0, 9, 9, 10}, new float[]{0, 9, 9, 10});
        // the lid, on its hinge along the back, flying open when the jack pops
        pPose.pushPose();
        if (since >= 0) {
            float open = (float) Math.min(1, since / 0.25) * Mth.DEG_TO_RAD * 115;
            pPose.translate(0, 8 / 16F, 3.5F / 16F);
            pPose.mulPose(Axis.XN.rotation(open));
            pPose.translate(0, -8 / 16F, -3.5F / 16F);
        }
        pose = pPose.last();
        cube(vc, pose, pLight, 3.5F, 8, 3.5F, 12.5F, 9.5F, 12.5F, new float[]{0, 8, 9, 9}, new float[]{8, 0, 16, 8}, new float[]{8, 0, 16, 8});
        cube(vc, pose, pLight, 7.25F, 9.5F, 7.25F, 8.75F, 10.25F, 8.75F, new float[]{8, 0, 10, 2}, new float[]{8, 0, 10, 2}, new float[]{8, 0, 10, 2});
        pPose.popPose();
        // the crank on its left side: the axle, and the arm and handle turning round it
        pose = pPose.last();
        cube(vc, pose, pLight, 2.5F, 4, 7.5F, 4, 5, 8.5F, new float[]{0, 10, 2, 12}, new float[]{0, 10, 2, 12}, new float[]{0, 10, 2, 12});
        pPose.pushPose();
        pPose.translate(0, AXLE_Y / 16F, AXLE_Z / 16F);
        pPose.mulPose(Axis.XP.rotation(angle));
        pose = pPose.last();
        cube(vc, pose, pLight, 1.5F, -2.5F, -0.75F, 2.5F, 1, 0.75F, new float[]{0, 10, 3, 15}, new float[]{0, 10, 3, 15}, new float[]{0, 10, 3, 15});
        cube(vc, pose, pLight, 0, -2.5F, -0.5F, 1.5F, -1.5F, 0.5F, new float[]{0, 12, 4, 14}, new float[]{0, 12, 4, 14}, new float[]{0, 12, 4, 14});
        pPose.popPose();
        if (since >= 0) {
            this.jack(pPose, pBuffers, pLight, vc, since);
        }
        if (winding) {
            float hy = (float) (AXLE_Y - HANDLE_R * Math.cos(angle)), hz = (float) (AXLE_Z - HANDLE_R * Math.sin(angle));
            this.leftArm(pPose, pBuffers, pLight, new Vector3f(0.75F / 16F, hy / 16F, hz / 16F));
        }
    }

    // The jack on his spring: coils up from the box's top, his head on them; the happy one overshoots and bounces, the
    // evil one shoots straight up and swells towards you.
    private void jack(PoseStack pPose, MultiBufferSource pBuffers, int pLight, VertexConsumer pBox, double since) {
        double rise, grow = 1;
        float lunge = 0;                                            // (towards the player, in 16ths)
        if (CrankState.good) {
            rise = 1 - Math.exp(-5 * since) * Math.cos(13 * since);
        } else {
            rise = Math.min(1, since / 0.15) * 0.45;                // (only a little way up: he comes at you instead)
            double k = Mth.clamp((since - 0.3) / 0.45, 0, 1);
            grow = 1 + 0.6 * k * k;                                 // (close, but stopping well short of the screen)
            lunge = (float) (3 * k * k);
        }
        float height = (float) (11 * rise);
        PoseStack.Pose pose = pPose.last();
        int coils = 7;
        for (int c = 0; c < coils; c++) {
            float y = 8 + height * c / coils, w = c % 2 == 0 ? 1.6F : 1.2F;
            cube(pBox, pose, pLight, 8 - w, y, 8 - w, 8 + w, y + 0.5F, 8 + w,
                    new float[]{0, 10, 3, 11}, new float[]{0, 10, 3, 11}, new float[]{0, 10, 3, 11});
        }
        pPose.pushPose();
        pPose.translate(8 / 16F, (8 + height + 4) / 16F, (8 + lunge) / 16F);
        pPose.scale((float) grow, (float) grow, (float) grow);
        pPose.translate(-8 / 16F, -(8 + height + 4) / 16F, -8 / 16F);
        VertexConsumer face = pBuffers.getBuffer(RenderType.entityCutout(CrankState.good ? HAPPY : EVIL));
        // (his face on all four sides, the picture's whole 40 by 48; his top from the hat's colour)
        float[] all = {0, 0, 16, 16}, top = {2.4F, 3.6F, 3.2F, 4.4F};
        cube(face, pPose.last(), pLight, 4.5F, 8 + height, 4.5F, 11.5F, 8 + height + 8.4F, 11.5F, all, top, top);
        pPose.popPose();
    }

    // The player's own left arm, reaching across from the bottom left, the hand on the crank's handle at pHand.
    private void leftArm(PoseStack pPose, MultiBufferSource pBuffers, int pLight, Vector3f pHand) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer renderer)) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        float scale = 1.4F, length = 10 / 16F * scale;
        Vector3f reach = new Vector3f(0.5F, 0.6F, -0.9F).normalize();                     // (from the shoulder to the hand)
        Vector3f shoulder = new Vector3f(pHand).sub(new Vector3f(reach).mul(length));
        pPose.pushPose();
        pPose.translate(shoulder.x, shoulder.y, shoulder.z);
        pPose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), reach));
        pPose.scale(scale, scale, scale);
        pPose.translate(-1 / 16F, 0, 0);                                                // (the arm's middle on the line)
        VertexConsumer skin = pBuffers.getBuffer(RenderType.entitySolid(mc.player.getSkin().texture()));
        for (ModelPart part : new ModelPart[]{model.leftArm, model.leftSleeve}) {
            PartPose kept = part.storePose();
            boolean visible = part.visible;
            part.setPos(0, 0, 0);
            part.setRotation(0, 0, 0);
            part.visible = true;
            part.render(pPose, part == model.leftSleeve ? pBuffers.getBuffer(RenderType.entityTranslucent(mc.player.getSkin().texture())) : skin,
                    pLight, OverlayTexture.NO_OVERLAY);
            part.loadPose(kept);
            part.visible = visible;
        }
        pPose.popPose();
    }

    // A box from (x0, y0, z0) to (x1, y1, z1) in 16ths, its four sides, top and bottom textured from the given
    // rectangles (in 16ths of the texture: u0, v0, u1, v1).
    private static void cube(VertexConsumer vc, PoseStack.Pose pose, int light, float x0, float y0, float z0, float x1, float y1, float z1,
                             float[] side, float[] top, float[] bottom) {
        float a = x0 / 16, b = y0 / 16, c = z0 / 16, d = x1 / 16, e = y1 / 16, f = z1 / 16;
        face(vc, pose, light, side, 0, 0, -1, d, b, c, a, b, c, a, e, c, d, e, c);   // north
        face(vc, pose, light, side, 0, 0, 1, a, b, f, d, b, f, d, e, f, a, e, f);    // south
        face(vc, pose, light, side, -1, 0, 0, a, b, c, a, b, f, a, e, f, a, e, c);   // west
        face(vc, pose, light, side, 1, 0, 0, d, b, f, d, b, c, d, e, c, d, e, f);    // east
        face(vc, pose, light, top, 0, 1, 0, a, e, f, d, e, f, d, e, c, a, e, c);     // up
        face(vc, pose, light, bottom, 0, -1, 0, a, b, c, d, b, c, d, b, f, a, b, f); // down
    }

    // A face's four corners, bottom left, bottom right, top right, top left (as seen from outside).
    private static void face(VertexConsumer vc, PoseStack.Pose pose, int light, float[] uv, float nx, float ny, float nz,
                             float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        float u0 = uv[0] / 16, v0 = uv[1] / 16, u1 = uv[2] / 16, v1 = uv[3] / 16;
        vertex(vc, pose, light, nx, ny, nz, x0, y0, z0, u0, v1);
        vertex(vc, pose, light, nx, ny, nz, x1, y1, z1, u1, v1);
        vertex(vc, pose, light, nx, ny, nz, x2, y2, z2, u1, v0);
        vertex(vc, pose, light, nx, ny, nz, x3, y3, z3, u0, v0);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, int light, float nx, float ny, float nz, float x, float y, float z, float u, float v) {
        vc.addVertex(pose, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
