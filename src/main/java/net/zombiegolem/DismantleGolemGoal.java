package net.zombiegolem;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.block.Blocks;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class DismantleGolemGoal extends Goal {
    private final ZombieEntity zombie;
    private IronGolemEntity golem;
    private boolean arrived;
    private int timer;
    private long nextAllowed;

    public DismantleGolemGoal(ZombieEntity zombie) {
        this.zombie = zombie;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    private ServerWorld world() { return (ServerWorld) zombie.getWorld(); }

    @Override public boolean canStart() {
        if (zombie.getWorld().isClient || zombie.getWorld().getTime() < nextAllowed) return false;
        golem = world().getEntitiesByClass(IronGolemEntity.class, zombie.getBoundingBox().expand(12),
                g -> g.isAlive()).stream()
                .min(Comparator.comparingDouble(zombie::squaredDistanceTo)).orElse(null);
        return golem != null;
    }

    @Override public boolean shouldContinue() { return golem != null && golem.isAlive() && zombie.isAlive(); }

    @Override public void start() { arrived = false; timer = 0; }

    @Override public void tick() {
        zombie.getLookControl().lookAt(golem, 30f, 30f);
        if (!arrived) {
            if (zombie.squaredDistanceTo(golem) > 6.0) { zombie.getNavigation().startMovingTo(golem, 1.0); return; }
            arrived = true;
            zombie.getNavigation().stop();
            golem.setAiDisabled(true);
            sound(SoundEvents.ENTITY_ZOMBIE_AMBIENT, 1.5f, 0.5f);
        }
        timer++;
        // constant beating: flinch + sparks every 8 ticks
        if (timer % 8 == 0 && timer < 110) {
            zombie.swingHand(Hand.MAIN_HAND);
            world().sendEntityStatus(golem, (byte) 2); // red hurt flash
            sound(SoundEvents.ENTITY_IRON_GOLEM_HURT, 1f, 0.7f);
            particles(ParticleTypes.ELECTRIC_SPARK, 15, 0.1);
            particles(ParticleTypes.CRIT, 10, 0.3);
        }
        if (timer == 20) rip(0.75f, 1, false);
        else if (timer == 50) rip(0.5f, -1, false);
        else if (timer == 80) rip(0.25f, 0, true);
        else if (timer == 110) finish();
    }

    /** Fling a body part off the golem: arms fly sideways, head flies up. */
    private void rip(float health, int side, boolean head) {
        golem.setHealth(golem.getMaxHealth() * health); // visible cracks
        sound(SoundEvents.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 1.5f, 0.6f);
        sound(SoundEvents.BLOCK_CHAIN_BREAK, 1.5f, 0.5f);
        particles(ParticleTypes.LAVA, 25, 0.3);
        particles(ParticleTypes.FLAME, 20, 0.15);
        double yaw = Math.toRadians(golem.getBodyYaw());
        double rx = Math.cos(yaw), rz = Math.sin(yaw);
        Vec3d at = golem.getPos();
        if (head) {
            part(at.x, at.y + 2.4, at.z, new Vec3d(rx * 0.1, 0.9, rz * 0.1));
        } else {
            part(at.x + rx * side * 0.9, at.y + 1.8, at.z + rz * side * 0.9,
                    new Vec3d(rx * side * 0.7, 0.45, rz * side * 0.7));
        }
    }

    private void finish() {
        Vec3d at = golem.getPos();
        particles(ParticleTypes.EXPLOSION, 3, 0.4);
        particles(ParticleTypes.LAVA, 40, 0.5);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            part(at.x, at.y + 1.3, at.z, new Vec3d(Math.cos(a) * 0.5, 0.5, Math.sin(a) * 0.5));
        }
        sound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1f, 1.3f);
        sound(SoundEvents.ENTITY_IRON_GOLEM_DEATH, 1.5f, 0.6f);
        golem.setAiDisabled(false);
        golem.damage(world().getDamageSources().mobAttack(zombie), 1000f);
    }

    private void part(double x, double y, double z, Vec3d vel) {
        ServerWorld w = world();
        if (!w.getBlockState(BlockPos.ofFloored(x, y, z)).isAir()) return;
        FallingBlockEntity fb = FallingBlockEntity.spawnFromBlock(w, BlockPos.ofFloored(x, y, z),
                Blocks.IRON_BLOCK.getDefaultState());
        fb.setDestroyedOnLanding();
        fb.dropItem = false;
        fb.setPosition(x, y, z);
        fb.setVelocity(vel);
        fb.velocityModified = true;
    }

    private void particles(ParticleEffect p, int n, double speed) {
        world().spawnParticles(p, golem.getX(), golem.getBodyY(0.6), golem.getZ(), n, 0.4, 0.6, 0.4, speed);
        world().spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.getDefaultState()),
                golem.getX(), golem.getBodyY(0.6), golem.getZ(), n, 0.4, 0.6, 0.4, 0.1);
    }

    private void sound(SoundEvent s, float vol, float pitch) {
        world().playSound(null, golem.getBlockPos(), s, SoundCategory.HOSTILE, vol, pitch);
    }

    @Override public void stop() {
        if (golem != null && golem.isAlive()) golem.setAiDisabled(false);
        golem = null;
        nextAllowed = zombie.getWorld().getTime() + 1200;
    }
}
