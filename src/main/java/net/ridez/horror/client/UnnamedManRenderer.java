package net.ridez.horror.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.ridez.horror.HorrorMod;
import net.ridez.horror.entity.custom.UnnamedManEntity;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

// Draws the unnamed man: not a box model but the smooth mesh in meshes/unnamed_man.json, on textures/entity/
// unnamed_man.png (both made by art/tools/unnamed_man_model.py, which draws previews with this same pose maths).
// His legs never move. His upper body leans out (forward, to the side and turned) as he reaches; his arms are placed
// each frame by two-bone IK from the shoulder to where the wrist should be (on his knee, or out at the item); his eyes
// turn in their sockets to follow the camera (or the item, while he reaches for it).
// The mesh's frame: blocks, his feet at y 0 in the middle of the chair's block, his face towards +z, +x his left.
public class UnnamedManRenderer extends EntityRenderer<UnnamedManEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "textures/entity/unnamed_man.png");
    private static final ResourceLocation MESH = ResourceLocation.fromNamespaceAndPath(HorrorMod.MOD_ID, "meshes/unnamed_man.json");
    // the lean at full stretch (as in the model script)
    private static final float LEAN_ROLL = (float) Math.toRadians(22), LEAN_PITCH = (float) Math.toRadians(48);
    private static final float EYE_YAW = (float) Math.toRadians(40), EYE_DOWN = (float) Math.toRadians(40), EYE_UP = (float) Math.toRadians(45);
    // The chair's arms, wings, back and seat in his frame (the left ones; the right are mirrored: from
    // models/block/wingback_chair.json), which his arms keep out of, and the ways his elbow may point (tried in turn).
    // (from art/tools/wingback_chair_model.py's boxes)
    private static final float[][] CHAIR = {{0.4375F, 0.6875F, -0.3125F, 0.6875F, 1.125F, 0.625F}, {0.4375F, 1.125F, -0.3125F, 0.625F, 1.9375F, -0.125F},
            {-0.625F, 0.6875F, -0.625F, 0.625F, 2.0F, -0.3125F}, {-0.4375F, 0.6875F, -0.3125F, 0.4375F, 0.875F, 0.625F}};
    private static final float ARM_R = 0.07F;
    private static final float[][] POLES = {{0.6F, -0.3F, -0.7F}, {0.3F, -0.9F, -0.3F}, {0.85F, -0.3F, -0.45F}, {0.8F, 0.35F, -0.5F}, {0.3F, 0.9F, -0.3F}};
    // reaching, the elbow moves smoothly from REACH_REST through REACH_MID (lifted out to the side, a little forward, as
    // the hand goes over the chair's arm) to REACH_END; the hand rises first, then goes out (as in the model script)
    private static final Vector3f REACH_REST = new Vector3f(0.6F, -0.3F, -0.7F), REACH_MID = new Vector3f(1.0F, 0.4F, 0.3F),
            REACH_END = new Vector3f(1.0F, 0.0F, 0.2F);
    private static final float REACH_ARC = 0.5F, REACH_DELAY = 0.2F;
    private static final double WATCH_RANGE = 24.0;          // he watches the camera this close; further, he stares ahead
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    private final ItemRenderer items;
    private Map<String, float[]> verts;
    private Map<String, int[]> quads;
    private Vector3f hip, shoulder, eyeL, eyeR, wristRest, restFingers;
    private Matrix3f headBasis;
    private float upperArm, forearm, handLength;

    public UnnamedManRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);
        this.shadowRadius = 0.5F;
        this.items = pContext.getItemRenderer();
        pContext.getResourceManager().getResource(MESH).ifPresent(resource -> {
            try (Reader reader = resource.openAsReader()) {
                this.load(JsonParser.parseReader(reader).getAsJsonObject());
            } catch (Exception e) {
                LOGGER.error("Couldn't read the unnamed man's mesh", e);
                this.verts = null;
            }
        });
    }

    private void load(JsonObject pJson) {
        JsonObject joints = pJson.getAsJsonObject("joints");
        this.hip = vec(joints.getAsJsonArray("hip"));
        this.shoulder = vec(joints.getAsJsonArray("shoulder"));
        this.eyeL = vec(joints.getAsJsonArray("eye_l"));
        this.eyeR = vec(joints.getAsJsonArray("eye_r"));
        this.wristRest = vec(joints.getAsJsonArray("wrist_rest"));
        this.restFingers = vec(joints.getAsJsonArray("rest_fingers"));
        JsonArray hb = joints.getAsJsonArray("head_basis");       // (rows)
        Vector3f r0 = vec(hb.get(0).getAsJsonArray()), r1 = vec(hb.get(1).getAsJsonArray()), r2 = vec(hb.get(2).getAsJsonArray());
        this.headBasis = new Matrix3f(r0.x, r1.x, r2.x, r0.y, r1.y, r2.y, r0.z, r1.z, r2.z);
        this.upperArm = joints.get("upper_arm").getAsFloat();
        this.forearm = joints.get("forearm").getAsFloat();
        this.handLength = joints.get("hand").getAsFloat();
        Map<String, float[]> v = new HashMap<>();
        Map<String, int[]> q = new HashMap<>();
        for (Map.Entry<String, com.google.gson.JsonElement> part : pJson.getAsJsonObject("parts").entrySet()) {
            JsonArray va = part.getValue().getAsJsonObject().getAsJsonArray("v");
            JsonArray qa = part.getValue().getAsJsonObject().getAsJsonArray("q");
            float[] fv = new float[va.size()];
            for (int i = 0; i < fv.length; i++) fv[i] = va.get(i).getAsFloat();
            int[] iq = new int[qa.size()];
            for (int i = 0; i < iq.length; i++) iq[i] = qa.get(i).getAsInt();
            v.put(part.getKey(), fv);
            q.put(part.getKey(), iq);
        }
        this.verts = v;
        this.quads = q;
    }

    private static Vector3f vec(JsonArray a) {
        return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    @Override
    public ResourceLocation getTextureLocation(UnnamedManEntity pEntity) {
        return TEXTURE;
    }

    @Override
    public void render(UnnamedManEntity pEntity, float pYaw, float pPartialTick, PoseStack pPoseStack, MultiBufferSource pBuffers, int pLight) {
        if (this.verts == null) {
            return;
        }
        float yaw = pEntity.getYRot();
        pPoseStack.pushPose();
        pPoseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        VertexConsumer out = pBuffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = OverlayTexture.NO_OVERLAY;

        // the reach: how far he leans out (0..1) and where the item is, in his frame
        float reach = pEntity.reach(pPartialTick);
        float lean = lean(reach);
        Vec3 at = pEntity.getPosition(pPartialTick);
        float yawRad = (float) Math.toRadians(yaw);
        Vector3f item = null;
        if (reach > 0) {
            Vector3f t = pEntity.target();
            item = new Vector3f((float) (t.x - at.x), (float) (t.y - at.y), (float) (t.z - at.z)).rotateY(yawRad);
        }
        int side = item != null && item.x < 0 ? -1 : 1;
        // turned towards the item, however far round it is; leaning forward only as much as it's in front of him
        float ang = item != null ? (float) Math.atan2(item.x, item.z) : side * 1.2F;
        float twist = Mth.clamp(0.35F * ang, -0.65F, 0.65F);
        float pitch = LEAN_PITCH * Mth.clamp(0.75F + 0.25F * Mth.cos(ang), 0.5F, 1.0F);   // (always forward, out from between the wings)
        Matrix3f upper = new Matrix3f().rotationY(twist * lean).rotateZ(-side * LEAN_ROLL * 0.5F * lean).rotateX(pitch * lean);

        this.draw("lower", pPoseStack, out, pLight, overlay);

        pPoseStack.pushPose();
        pPoseStack.translate(this.hip.x, this.hip.y, this.hip.z);
        pPoseStack.mulPose(new Quaternionf().setFromNormalized(upper));
        this.draw("upper", pPoseStack, out, pLight, overlay);
        pPoseStack.popPose();

        // the eyes: on whoever's looking (the camera), or on the item while he reaches for it
        Vector3f look;
        if (reach > 0 && reach < UnnamedManEntity.GRAB && item != null) {
            look = item;
        } else {
            Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 d = cam.subtract(at);
            look = d.lengthSqr() < WATCH_RANGE * WATCH_RANGE ? new Vector3f((float) d.x, (float) d.y, (float) d.z).rotateY(yawRad) : null;
        }
        Matrix3f head = new Matrix3f(upper).mul(this.headBasis);
        // (both eyes turned the same way, aimed from between them, so he looks straight at you rather than squinting)
        float ey = 0.0F, ep = 0.0F;
        if (look != null) {
            Vector3f mid = this.moved(this.eyeL, upper).add(this.moved(this.eyeR, upper)).mul(0.5F);
            Vector3f v = new Matrix3f(head).transpose().transform(new Vector3f(look).sub(mid));
            ey = Mth.clamp((float) Math.atan2(v.x, v.z), -EYE_YAW, EYE_YAW);
            ep = Mth.clamp((float) Math.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z)), -EYE_DOWN, EYE_UP);
        }
        for (Vector3f eye : new Vector3f[]{this.eyeL, this.eyeR}) {
            Vector3f c = this.moved(eye, upper);
            pPoseStack.pushPose();
            pPoseStack.translate(c.x, c.y, c.z);
            pPoseStack.mulPose(new Quaternionf().setFromNormalized(head));
            pPoseStack.mulPose(Axis.YP.rotation(ey));
            pPoseStack.mulPose(Axis.XP.rotation(-ep));
            this.draw("eye", pPoseStack, out, pLight, overlay);
            pPoseStack.popPose();
        }

        // the arms
        for (int sx : new int[]{1, -1}) {
            String s = sx > 0 ? "_l" : "_r";
            Vector3f sh = this.moved(new Vector3f(this.shoulder.x * sx, this.shoulder.y, this.shoulder.z), upper);
            Vector3f rest = new Vector3f(this.wristRest.x * sx, this.wristRest.y, this.wristRest.z);
            Vector3f restF = new Vector3f(this.restFingers.x * sx, this.restFingers.y, this.restFingers.z);
            Vector3f wrist = new Vector3f(rest);
            Vector3f fingers = new Vector3f(restF);
            if (item != null && sx == side && lean > 0) {
                // out to the item, lifted up and over the chair's arm on the way
                Vector3f f = new Vector3f(item).sub(sh).normalize().add(0.0F, -0.35F, 0.0F).normalize();
                Vector3f w = new Vector3f(item).sub(new Vector3f(f).mul(0.13F)).add(0.0F, 0.035F, 0.0F);
                float outward = smooth(REACH_DELAY, 1.0F, lean);
                float lift = REACH_ARC * Mth.sin((float) Math.PI * Math.min(1.0F, lean / (1.0F - REACH_DELAY / 2.0F)));
                wrist.lerp(w, outward).add(0.0F, lift, 0.0F);
                fingers.lerp(f, outward).normalize();
                if (pEntity.throwing() && reach > UnnamedManEntity.GRAB) {
                    // throwing it back: drawn back up by his shoulder, then flung at the giver's face
                    Vector3f at2 = toLocal(pEntity.fling(), at, yawRad);
                    Vector3f aim = new Vector3f(at2).sub(sh).normalize();
                    Vector3f windup = new Vector3f(sh).add(0.1F * sx, 0.28F, -0.05F);
                    Vector3f fling = new Vector3f(sh).add(new Vector3f(aim).mul(0.98F));
                    if (reach < UnnamedManEntity.THROW_AT) {
                        float t = ease((reach - UnnamedManEntity.GRAB) / (UnnamedManEntity.THROW_AT - UnnamedManEntity.GRAB));
                        wrist.set(w).lerp(windup, t);
                        fingers.set(f).lerp(new Vector3f(0.0F, 1.0F, 0.0F), t).normalize();
                    } else if (reach < UnnamedManEntity.BACK_FROM) {
                        float t = Mth.clamp((reach - UnnamedManEntity.THROW_AT) / 3.0F, 0.0F, 1.0F);
                        wrist.set(windup).lerp(fling, t);
                        fingers.set(0.0F, 1.0F, 0.0F).lerp(aim, t).normalize();
                    } else {
                        wrist.set(rest).lerp(fling, lean);
                        fingers.set(restF).lerp(aim, lean).normalize();
                    }
                }
            }
            boolean reaching = item != null && sx == side && lean > 0;
            Vector3f[] ik = reaching ? ik(sh, wrist, this.upperArm, this.forearm, reachPole(lean, sx))
                    : this.armIk(sh, wrist, fingers, sx);                // elbow, wrist (in reach), bend direction
            Vector3f back = new Vector3f(ik[2]).negate();
            this.drawAt("upper_arm" + s, sh, frame(new Vector3f(sh).sub(ik[0]), back), pPoseStack, out, pLight, overlay);
            this.drawAt("forearm" + s, ik[0], frame(new Vector3f(ik[0]).sub(ik[1]), back), pPoseStack, out, pLight, overlay);
            Matrix3f hand = handFrame(fingers);
            this.drawAt("hand" + s, ik[1], hand, pPoseStack, out, pLight, overlay);

            // what he's taken, under his palm (in the reaching hand, until it's gone)
            ItemStack held = pEntity.held();
            if (sx == side && !held.isEmpty() && reach >= UnnamedManEntity.GRAB && item != null) {
                Vector3f p = new Vector3f(ik[1]).add(new Vector3f(fingers).mul(0.09F))
                        .sub(hand.transform(new Vector3f(0.0F, 0.0F, 1.0F)).mul(0.04F));
                pPoseStack.pushPose();
                pPoseStack.translate(p.x, p.y, p.z);
                pPoseStack.mulPose(new Quaternionf().setFromNormalized(hand));
                pPoseStack.scale(0.55F, 0.55F, 0.55F);
                this.items.renderStatic(held, ItemDisplayContext.GROUND, pLight, overlay, pPoseStack, pBuffers, pEntity.level(), pEntity.getId());
                pPoseStack.popPose();
            }
        }
        pPoseStack.popPose();
        super.render(pEntity, pYaw, pPartialTick, pPoseStack, pBuffers, pLight);
    }

    private static Vector3f toLocal(Vector3f pWorld, Vec3 pAt, float pYawRad) {
        return new Vector3f((float) (pWorld.x - pAt.x), (float) (pWorld.y - pAt.y), (float) (pWorld.z - pAt.z)).rotateY(pYawRad);
    }

    // The arm's IK, the elbow pointing the first way (down and out first) that keeps the arm out of the chair.
    private static float smooth(float pA, float pB, float pX) {
        float t = Mth.clamp((pX - pA) / (pB - pA), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static Vector3f reachPole(float pLean, int pSx) {
        Vector3f r = new Vector3f(REACH_REST.x * pSx, REACH_REST.y, REACH_REST.z);
        Vector3f m = new Vector3f(REACH_MID.x * pSx, REACH_MID.y, REACH_MID.z);
        Vector3f e = new Vector3f(REACH_END.x * pSx, REACH_END.y, REACH_END.z);
        Vector3f a = new Vector3f(r).lerp(m, pLean), b = new Vector3f(m).lerp(e, pLean);
        return a.lerp(b, pLean).normalize();
    }

    private Vector3f[] armIk(Vector3f pShoulder, Vector3f pWrist, Vector3f pFingers, int pSx) {
        Vector3f[] first = null;
        for (float[] p : POLES) {
            Vector3f[] r = ik(pShoulder, pWrist, this.upperArm, this.forearm, new Vector3f(p[0] * pSx, p[1], p[2]));
            if (first == null) first = r;
            Vector3f tip = new Vector3f(pFingers).mul(this.handLength).add(r[1]);
            if (clear(pShoulder, r[0], r[1], tip)) return r;
        }
        return first;
    }

    private static boolean clear(Vector3f pShoulder, Vector3f pElbow, Vector3f pWrist, Vector3f pTip) {
        Vector3f q = new Vector3f();
        for (int k = 2; k <= 10; k++) {
            float t = k / 10.0F;
            if (inChair(pShoulder.lerp(pElbow, t, q)) || inChair(pElbow.lerp(pWrist, t, q)) || inChair(pWrist.lerp(pTip, t, q))) return false;
        }
        return true;
    }

    // the hand's frame: fingers along pFingers, the back of the hand up (or forward, as it hangs straight down)
    private static Matrix3f handFrame(Vector3f pFingers) {
        float k = Math.abs(pFingers.y);
        Vector3f ref = new Vector3f(0.0F, 1.0F - k, k).normalize();
        return frame(new Vector3f(pFingers).negate(), ref);
    }

    private static boolean inChair(Vector3f p) {
        for (float[] b : CHAIR) {
            for (int sx = -1; sx <= 1; sx += 2) {
                float lo = sx > 0 ? b[0] : -b[3], hi = sx > 0 ? b[3] : -b[0];
                if (p.x > lo - ARM_R && p.x < hi + ARM_R && p.y > b[1] - ARM_R && p.y < b[4] + ARM_R
                        && p.z > b[2] - ARM_R && p.z < b[5] + ARM_R) return true;
            }
        }
        return false;
    }

    // a point on his upper body, where the lean takes it
    private Vector3f moved(Vector3f pRest, Matrix3f pUpper) {
        return pUpper.transform(new Vector3f(pRest).sub(this.hip)).add(this.hip);
    }

    // the lean (0..1) through the reach: out slowly, held, back slowly
    private static float lean(float pReach) {
        if (pReach <= UnnamedManEntity.LEAN_FROM || pReach >= UnnamedManEntity.BACK_TO) {
            return 0.0F;
        }
        if (pReach < UnnamedManEntity.LEAN_TO) {
            return ease((pReach - UnnamedManEntity.LEAN_FROM) / (UnnamedManEntity.LEAN_TO - UnnamedManEntity.LEAN_FROM));
        }
        if (pReach < UnnamedManEntity.BACK_FROM) {
            return 1.0F;
        }
        return 1.0F - ease((pReach - UnnamedManEntity.BACK_FROM) / (UnnamedManEntity.BACK_TO - UnnamedManEntity.BACK_FROM));
    }

    private static float ease(float pT) {
        return 0.5F - 0.5F * Mth.cos((float) Math.PI * Mth.clamp(pT, 0.0F, 1.0F));
    }

    // Two-bone IK: the elbow, the wrist (pulled in if out of reach) and the direction the elbow points.
    private static Vector3f[] ik(Vector3f pRoot, Vector3f pTarget, float pA, float pB, Vector3f pPole) {
        Vector3f v = new Vector3f(pTarget).sub(pRoot);
        float d = Mth.clamp(v.length(), Math.abs(pA - pB) + 1.0E-3F, pA + pB - 1.0E-4F);
        Vector3f u = v.normalize();
        Vector3f wrist = new Vector3f(u).mul(d).add(pRoot);
        float ca = (pA * pA + d * d - pB * pB) / (2.0F * pA * d);
        Vector3f p = new Vector3f(pPole).sub(new Vector3f(u).mul(pPole.dot(u))).normalize();
        Vector3f elbow = new Vector3f(pRoot).add(new Vector3f(u).mul(pA * ca)).add(new Vector3f(p).mul(pA * (float) Math.sqrt(Math.max(0.0F, 1.0F - ca * ca))));
        return new Vector3f[]{elbow, wrist, p};
    }

    // a part's frame: its y axis along pY, its z axis (its front) as near pFront as it can be
    private static Matrix3f frame(Vector3f pY, Vector3f pFront) {
        Vector3f y = new Vector3f(pY).normalize();
        Vector3f z = new Vector3f(pFront).sub(new Vector3f(y).mul(pFront.dot(y))).normalize();
        Vector3f x = new Vector3f(y).cross(z);
        return new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z);
    }

    private void drawAt(String pPart, Vector3f pAt, Matrix3f pFrame, PoseStack pPoseStack, VertexConsumer pOut, int pLight, int pOverlay) {
        pPoseStack.pushPose();
        pPoseStack.translate(pAt.x, pAt.y, pAt.z);
        pPoseStack.mulPose(new Quaternionf().setFromNormalized(pFrame));
        this.draw(pPart, pPoseStack, pOut, pLight, pOverlay);
        pPoseStack.popPose();
    }

    private void draw(String pPart, PoseStack pPoseStack, VertexConsumer pOut, int pLight, int pOverlay) {
        float[] v = this.verts.get(pPart);
        int[] q = this.quads.get(pPart);
        if (v == null || q == null) {
            return;
        }
        PoseStack.Pose pose = pPoseStack.last();
        for (int i : q) {
            int k = i * 8;
            pOut.addVertex(pose, v[k], v[k + 1], v[k + 2]).setColor(-1).setUv(v[k + 6], v[k + 7])
                    .setOverlay(pOverlay).setLight(pLight).setNormal(pose, v[k + 3], v[k + 4], v[k + 5]);
        }
    }
}
