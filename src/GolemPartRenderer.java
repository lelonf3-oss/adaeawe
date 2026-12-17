package net.zombiegolem;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Draws the real iron golem head / arm model (same texture) as a flying entity. */
public class GolemPartRenderer extends EntityRenderer<GolemPartEntity> {
    private static final Identifier TEX = Identifier.of("minecraft", "textures/entity/iron_golem/iron_golem.png");
    private final ModelPart head;
    private final ModelPart arm;

    public GolemPartRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        head = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4f, -5f, -4f, 8f, 10f, 8f)
                .uv(24, 0).cuboid(-1f, 0f, -6f, 2f, 4f, 2f));
        arm = build(ModelPartBuilder.create().uv(60, 21).cuboid(-2f, -15f, -3f, 4f, 30f, 6f));
    }

    private static ModelPart build(ModelPartBuilder b) {
        ModelData md = new ModelData();
        md.getRoot().addChild("p", b, ModelTransform.NONE);
        return TexturedModelData.of(md, 128, 128).createModel().getChild("p");
    }

    @Override public Identifier getTexture(GolemPartEntity e) { return TEX; }

    @Override public void render(GolemPartEntity e, float yaw, float td, MatrixStack m, VertexConsumerProvider vcp, int light) {
        boolean isArm = e.getPartType() == 1;
        m.push();
        m.translate(0, 0.3, 0);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - yaw));
        if (!e.isHeld()) {
            if (!e.isOnGround()) {
                float t = (e.age + td) * 30f;
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(t));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(t * 0.6f));
            } else if (isArm) {
                m.translate(0, -0.1, 0);
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90f));
            }
        }
        float s = 1f - e.getBites() * 0.22f;
        m.scale(s, s, s);
        m.scale(-1f, -1f, 1f);
        (isArm ? arm : head).render(m, vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(TEX)), light, OverlayTexture.DEFAULT_UV);
        m.pop();
    }
}
