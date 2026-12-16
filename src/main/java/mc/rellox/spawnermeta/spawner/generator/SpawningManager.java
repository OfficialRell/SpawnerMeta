package mc.rellox.spawnermeta.spawner.generator;

import io.github.rvskele.paperlib.PaperLib;
import mc.rellox.spawnermeta.SpawnerMeta;
import mc.rellox.spawnermeta.api.spawner.ISpawner;
import mc.rellox.spawnermeta.api.spawner.location.ISelector;
import mc.rellox.spawnermeta.configuration.Settings;
import mc.rellox.spawnermeta.hook.HookRegistry;
import mc.rellox.spawnermeta.spawner.type.SpawnerType;
import mc.rellox.spawnermeta.utility.Utility;
import mc.rellox.spawnermeta.utility.reflect.Reflect.RF;
import mc.rellox.spawnermeta.utility.reflect.type.Invoker;
import mc.rellox.spawnermeta.version.Version;
import mc.rellox.spawnermeta.version.Version.VersionType;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attributable;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.*;
import org.bukkit.entity.EnderDragon.Phase;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.util.Consumer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

@SuppressWarnings("deprecation")
public final class SpawningManager {

    public static void initialize() {}

    private static final Map<UUID, Boolean> NERF_SPAWNER_CACHE = new ConcurrentHashMap<>();

    public static List<Entity> spawn(ISpawner spawner, SpawnerType type, ISelector selector, int count) {
        List<Entity> entities;
        try {
            Settings s = Settings.settings;

            Block block = spawner.block();
            Invoker<Entity> invoker = spawner(block);
            Consumer<Entity> modifier = modifier(spawner, type);

            Class<?> clazz = type.entity().getEntityClass();
            if(LivingEntity.class.isAssignableFrom(clazz)
                    && HookRegistry.WILD_STACKER.exists()
                    && HookRegistry.WILD_STACKER.stacking(type, spawner.center())) {
                entities = HookRegistry.WILD_STACKER.combine(spawner, type, selector, count);
            } else {
                entities = new ArrayList<>(count);
                for(int i = 0; i < count; i++) {
                    Location at = selector.get();
                    Entity entity = invoker.invoke(at, clazz, modifier, s.spawn_reason);
                    if(entity == null || !entity.isValid()) continue;
                    entities.add(entity);
                    particle(at);
                }
            }
            return entities;
        } catch(Exception e) {
            RF.debug(e);
        }
        return new ArrayList<>();
    }

    private static Consumer<Entity> modifier(ISpawner spawner, SpawnerType type) {
        final Consumer<Entity> modifier, m = base(spawner);

        if(type == SpawnerType.SLIME || type == SpawnerType.MAGMA_CUBE) {
            modifier = entity -> {
                m.accept(entity);
                if(entity instanceof Slime slime)
                    slime.setSize(Settings.settings.slime_size.getAsInt());
            };
        } else if(type == SpawnerType.EXPERIENCE_ORB) {
            modifier = entity -> {
                m.accept(entity);
                if(entity instanceof ExperienceOrb orb)
                    orb.setExperience(1);
            };
        } else modifier = m;
        return modifier;
    }

    public static Entity spawn(ISpawner spawner, SpawnerType type, ISelector selector) {
        try {
            Settings s = Settings.settings;

            Block block = spawner.block();
            Invoker<Entity> invoker = spawner(block);
            Consumer<Entity> modifier = modifier(spawner, type);
            Location at = selector.get();
            Class<?> clazz = type.entity().getEntityClass();
            Entity entity = invoker.invoke(at, clazz, modifier, s.spawn_reason);

            if(entity != null) particle(at);

            return entity;
        } catch(Exception e) {
            RF.debug(e);
        }
        return null;
    }

    private static Invoker<Entity> spawner(Block block) {
        return RF.order(
                        block.getWorld(),
                        "spawn",
                        Location.class,
                        Class.class,
                        Version.TYPE.atleast(VersionType.v_20_2)
                                ? java.util.function.Consumer.class
                                : org.bukkit.util.Consumer.class,
                        SpawnReason.class
                )
                .as(Entity.class);
    }

    private static final BiConsumer<ISpawner, Entity> modifier = (spawner, entity) -> {
        try {
            if(entity instanceof EnderDragon dragon) dragon.setPhase(Phase.CIRCLING);
            Settings s = Settings.settings;
            if(!s.entity_movement
                    && entity instanceof Attributable le) {
                AttributeInstance at = le.getAttribute(Utility.attribute_speed);
                if(at != null) at.setBaseValue(0);
            }
            if(s.check_spawner_nerf && entity instanceof Mob mob) {
                if(isSpawnerNerfed(mob.getWorld())) {
                    mob.setAware(false);
                }
            }
            if(!s.spawn_babies && entity instanceof Ageable ageable) ageable.setAdult();
            if(!s.spawn_with_equipment && entity instanceof LivingEntity a) {
                EntityEquipment e = a.getEquipment();
                e.clear();
            }

            if(!s.spawn_jockeys) {
                if(entity.getType() == EntityType.ZOMBIE) {
                    runLater(entity, () -> {
                        Entity vehicle = entity.getVehicle();
                        if(vehicle != null) vehicle.remove();
                    });
                } else if(entity.getType() == EntityType.SPIDER) {
                    runLater(entity, () -> {
                        var passengers = entity.getPassengers();
                        if(!passengers.isEmpty())
                            passengers.forEach(Entity::remove);
                    });
                }
            }

            if(s.send_spawning_event) {
                SpawnerMetaSpawnEvent event = new SpawnerMetaSpawnEvent(entity, spawner);
                entity.getServer().getPluginManager().callEvent(event);
            }
            if(s.silent_entities.contains(spawner.getType()))
                entity.setSilent(true);
        } catch(Exception e) {
            RF.debug(e);
        }
    };

    private static void runLater(Entity entity, Runnable runnable) {
        SpawnerMeta.scheduler().runAtEntityLater(entity, runnable, 1);
    }

    public static Consumer<Entity> base(ISpawner spawner) {
        return entity -> modifier.accept(spawner, entity);
    }

    public static void modify(Entity entity) {
        try {
            if(entity instanceof EnderDragon dragon) dragon.setPhase(Phase.CIRCLING);
            Settings s = Settings.settings;
            if(!s.entity_movement
                    && entity instanceof Attributable attributable) {
                AttributeInstance instance = attributable.getAttribute(Utility.attribute_speed);
                if(instance != null) instance.setBaseValue(0);
            }
            if(s.check_spawner_nerf && entity instanceof Mob mob) {
                if(isSpawnerNerfed(mob.getWorld())) {
                    mob.setAware(false);
                }
            }
        } catch(Exception e) {
            RF.debug(e);
        }
    }

    public static void particle(Location loc) {
        if(!Settings.settings.spawning_particles) return;
        loc.getWorld().spawnParticle(Particle.CLOUD, loc.add(0, 0.25, 0),
                5, 0.2, 0.2, 0.2, 0.1);
    }

    public static void unlink(Block block) {
        if(!HookRegistry.WILD_STACKER.exists()) return;
        HookRegistry.WILD_STACKER.unlink(block);
    }

    public static class SpawnerMetaSpawnEvent extends SpawnerSpawnEvent {

        public final ISpawner spawner;

        public SpawnerMetaSpawnEvent(Entity spawnee, ISpawner spawner) {
            super(spawnee, (CreatureSpawner) PaperLib.getBlockState(spawner.block(), false).getState());
            this.spawner = spawner;
        }

    }

    private static boolean isSpawnerNerfed(World world) {
        return NERF_SPAWNER_CACHE.computeIfAbsent(world.getUID(),
                id -> isSpawnerNerfed0(world));
    }

    private static boolean isSpawnerNerfed0(World world) {
        try {
            Object handle = RF.direct(world, "getHandle");

            if(PaperLib.isPaper() && Version.TYPE.atleast(VersionType.v_26_4)) {
                Object paper_config = RF.direct(handle, "paperConfig");
                Object entities = RF.fetch(paper_config, "entities");
                Object spawning = RF.fetch(entities, "spawning");
                Object spawner_mobs = RF.fetch(spawning, "spawnerMobs");

                return RF.access(spawner_mobs, "nerf")
                        .as(boolean.class)
                        .get(false);
            }

            Object spigot_config = RF.fetch(handle, "spigotConfig");
            return RF.access(spigot_config, "nerfSpawnerMobs")
                    .as(boolean.class)
                    .get(false);
        } catch(Exception e) {
            RF.debug(e);
            return false;
        }
    }

    public static void removeWorldFromCache(World world) {
        NERF_SPAWNER_CACHE.remove(world.getUID());
    }

}
