package net.zombiegolem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A torn-off golem part (0 = head, 1 = arm). Held in the zombie's hands, thrown, or eaten. */
public class GolemPartEntity extends Entity {
    private static final TrackedData<Integer> PART = DataTracker.registerData(GolemPartEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> HELD = DataTracker.registerData(GolemPartEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> BITES = DataTracker.registerData(GolemPartEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private boolean landed;

    public GolemPartEntity(EntityType<?> type, World world) { super(type, world); }

    @Override protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(PART, 0);
        builder.add(HELD, true);
        builder.add(BITES, 0);
    }

    public int getPartType() { return dataTracker.get(PART); }
    public void setPartType(int t) { dataTracker.set(PART, t); }
    public boolean isHeld() { return dataTracker.get(HELD); }
    public void setHeld(boolean h) { dataTracker.set(HELD, h); }
    public int getBites() { return dataTracker.get(BITES); }
    public void setBites(int b) { dataTracker.set(BITES, b); }

    @Override public void tick() {
        super.tick();
        if (!isHeld()) {
            setVelocity(getVelocity().add(0, -0.05, 0));
            move(MovementType.SELF, getVelocity());
            Vec3d v = getVelocity();
            float f = isOnGround() ? 0.6f : 0.99f;
            setVelocity(v.x * f, (isOnGround() && v.y < 0) ? v.y * -0.3 : v.y * 0.98, v.z * f);
        }
        if (!getWorld().isClient) {
            ServerWorld w = (ServerWorld) getWorld();
            if (!isHeld() && isOnGround() && !landed) {
                landed = true;
                w.playSound(null, getX(), getY(), getZ(), SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 1f, 0.9f);
                w.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.getDefaultState()),
                        getX(), getY() + 0.2, getZ(), 30, 0.3, 0.2, 0.3, 0.15);
            }
            if (age > 220) {
                w.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.getDefaultState()),
                        getX(), getY() + 0.3, getZ(), 30, 0.3, 0.3, 0.3, 0.1);
                discard();
            }
        }
    }

    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {}
    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
