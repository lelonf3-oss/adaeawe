package net.zombiegolem.mixin;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
    // Golems never target zombies, so the zombie can walk up to them.
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void zg$noAggro(LivingEntity target, CallbackInfo ci) {
        if ((Object) this instanceof IronGolemEntity && target instanceof ZombieEntity) ci.cancel();
    }
}
