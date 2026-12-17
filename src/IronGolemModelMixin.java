package net.zombiegolem.mixin;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.IronGolemEntityModel;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the golem's real model parts. A BARRIER item in a slot (synced to the client) is the marker. */
@Mixin(IronGolemEntityModel.class)
public abstract class IronGolemModelMixin {
    @Shadow @Final private ModelPart head;
    @Shadow @Final private ModelPart rightArm;
    @Shadow @Final private ModelPart leftArm;

    @Inject(method = "setAngles(Lnet/minecraft/entity/passive/IronGolemEntity;FFFFF)V", at = @At("TAIL"))
    private void zg$hideParts(IronGolemEntity e, float a, float b, float c, float d, float f, CallbackInfo ci) {
        rightArm.visible = !e.getEquippedStack(EquipmentSlot.MAINHAND).isOf(Items.BARRIER);
        leftArm.visible = !e.getEquippedStack(EquipmentSlot.OFFHAND).isOf(Items.BARRIER);
        head.visible = !e.getEquippedStack(EquipmentSlot.HEAD).isOf(Items.BARRIER);
    }
}
