package net.zombiegolem;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Zombie walks up, beats the golem, rips off both arms (throws them) and the head (eats it), then wrecks the rest. */
public class DismantleGolemGoal extends Goal {
    private final ZombieEntity zombie;
    private IronGolemEntity golem;
    private GolemPartEntity held;
    private boolean arrived;
    private int timer, bites;
    private long nextAllowed;

    public DismantleGolemGoal(ZombieEntity zombie) {
        this.zombie = zombie;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    private ServerWorld world() { return (ServerWorld) zombie.getWorld(); }

    @Override public boolean canStart() {
        if (zombie.getWorld().isClient || zombie.getWorld().getTime() < nextAllowed) return false;
        golem = world().getEntitiesByClass(IronGolemEntity.class, zombie.getBoundingBox().expand(12),
                g -> g.isAlive() && g.getEquippedStack(EquipmentSlot.HEAD).isEmpty()).stream()
                .min(Comparator.comparingDouble(zombie::squaredDistanceTo)).orElse(null);
        return golem != null;
    }

    @Override public boolean shouldContinue() {
        return zombie.isAlive() && golem != null && (golem.isAlive() || (timer >= 140 && timer < 170));
    }

    @Override public void start() { arrived = false; timer = 0; bites = 0; held = null; }

    @Override public void tick() {
        zombie.getLookControl().lookAt(golem, 30f, 30f);
        if (!arrived) {
            if (zombie.squaredDistanceTo(golem) > 6.0) { zombie.getNavigation().startMovingTo(golem, 1.0); return; }
            arrived = true;
            zombie.getNavigation().stop();
            zombie.setAttacking(true); // arms stretched out in front
            golem.setAiDisabled(true);
            sound(SoundEvents.ENTITY_ZOMBIE_AMBIENT, 1.5f, 0.5f);
        }
        timer++;
        if (held != null) follow();
        if (timer < 80 && timer % 8 == 0) hit();

        if (timer == 20) rip(EquipmentSlot.MAINHAND, 1);
        else if (timer == 40) throwHeld(-35f);
        else if (timer == 50) rip(EquipmentSlot.OFFHAND, 1);
        else if (timer == 70) throwHeld(40f);
        else if (timer == 80) rip(EquipmentSlot.HEAD, 0);
        else if (timer == 92 || timer == 104 || timer == 116 || timer == 128) bite();
        else if (timer == 140) finish();
    }

    private void follow() {
        Vec3d f = Vec3d.fromPolar(0f, zombie.getYaw());
        boolean eating = held.getPartType() == 0 && timer >= 90;
        double fwd = eating ? 0.35 : (held.getPartType() == 0 ? 0.6 : 0.7);
        double center = eating ? 1.75 : 1.45;
        held.refreshPositionAndAngles(zombie.getX() + f.x * fwd, zombie.getY() + center - 0.3, zombie.getZ() + f.z * fwd,
                zombie.getYaw() + (held.getPartType() == 0 ? 180f : 0f), 0f);
        held.setVelocity(Vec3d.ZERO);
    }

    private void mark(EquipmentSlot slot) {
        golem.equipStack(slot, new ItemStack(Items.BARRIER)); // client hides that part of the real golem model
        golem.setEquipmentDropChance(slot, 0f);
    }

    private void hit() {
        zombie.swingHand(Hand.MAIN_HAND);
        sound(SoundEvents.ENTITY_IRON_GOLEM_HURT, 1f, 0.7f);
        particles(ParticleTypes.ELECTRIC_SPARK, 15, 0.1);
        particles(ParticleTypes.CRIT, 10, 0.3);
    }

    private void rip(EquipmentSlot slot, int type) {
        mark(slot);
        zombie.swingHand(Hand.MAIN_HAND);
        sound(SoundEvents.ENTITY_ZOMBIE_ATTACK_IRON_DOOR, 1.5f, 0.6f);
        sound(SoundEvents.BLOCK_CHAIN_BREAK, 1.5f, 0.5f);
        sound(SoundEvents.ENTITY_IRON_GOLEM_DAMAGE, 1.5f, 0.5f);
        particles(ParticleTypes.LAVA, 35, 0.3);
        particles(ParticleTypes.FLAME, 25, 0.15);
        particles(ParticleTypes.EXPLOSION, 1, 0);
        if (slot == EquipmentSlot.HEAD) type = 0;
        held = new GolemPartEntity(ModEntities.GOLEM_PART, world());
        held.setPartType(type);
        held.setHeld(true);
        follow();
        world().spawnEntity(held);
        bites = 0;
    }

    private void throwHeld(float degrees) {
        if (held == null) return;
        zombie.swingHand(Hand.MAIN_HAND);
        sound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.5f);
        held.setHeld(false);
        held.setVelocity(Vec3d.fromPolar(-25f, zombie.getYaw() + degrees).multiply(1.1));
        held.velocityModified = true;
        held = null;
    }

    private void bite() {
        if (held == null) return;
        bites++;
        zombie.swingHand(Hand.MAIN_HAND);
        sound(SoundEvents.ENTITY_GENERIC_EAT, 1.5f, 0.6f);
        world().spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.IRON_INGOT)),
                zombie.getX(), zombie.getEyeY(), zombie.getZ(), 15, 0.2, 0.1, 0.2, 0.1);
        held.setBites(bites);
        if (bites >= 4) { held.discard(); held = null; }
    }

    private void finish() {
        particles(ParticleTypes.EXPLOSION, 3, 0.4);
        particles(ParticleTypes.LAVA, 50, 0.5);
        sound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1f, 1.3f);
        sound(SoundEvents.ENTITY_IRON_GOLEM_DEATH, 1.5f, 0.6f);
        golem.setAiDisabled(false);
        golem.damage(world().getDamageSources().mobAttack(zombie), 1000f);
    }

    private void particles(ParticleEffect p, int n, double speed) {
        world().spawnParticles(p, golem.getX(), golem.getBodyY(0.6), golem.getZ(), n, 0.4, 0.6, 0.4, speed);
        world().spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.getDefaultState()),
                golem.getX(), golem.getBodyY(0.6), golem.getZ(), n, 0.4, 0.6, 0.4, 0.1);
    }

    private void sound(SoundEvent s, float vol, float pitch) {
        world().playSound(null, BlockPos.ofFloored(zombie.getX(), zombie.getY(), zombie.getZ()), s, SoundCategory.HOSTILE, vol, pitch);
    }

    @Override public void stop() {
        if (held != null) { held.discard(); held = null; }
        zombie.setAttacking(false);
        if (golem != null && golem.isAlive()) {
            golem.setAiDisabled(false);
            golem.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            golem.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            golem.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
        }
        golem = null;
        nextAllowed = zombie.getWorld().getTime() + 1200;
    }
}
