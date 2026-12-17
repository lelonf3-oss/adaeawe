package net.zombiegolem;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEntities {
    public static final EntityType<GolemPartEntity> GOLEM_PART = Registry.register(Registries.ENTITY_TYPE,
            Identifier.of("zombiegolem", "golem_part"),
            EntityType.Builder.<GolemPartEntity>create(GolemPartEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6f, 0.6f).maxTrackingRange(10).trackingTickInterval(1).build("golem_part"));
    public static void init() {}
}
