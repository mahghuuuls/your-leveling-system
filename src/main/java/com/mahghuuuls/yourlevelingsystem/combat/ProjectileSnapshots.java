package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.Tags;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.eventhandler.EventBus;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * Stores a {@link ProjectileSnapshot} on every server-side {@link EntityArrow}, the base class of
 * vanilla arrows and of the Spartan and Ice and Fire projectiles. Register once at pre-init.
 */
public final class ProjectileSnapshots {

    private static final ResourceLocation KEY = new ResourceLocation(Tags.MOD_ID, "projectile_snapshot");

    @CapabilityInject(ProjectileSnapshot.class)
    private static Capability<ProjectileSnapshot> capability;

    private ProjectileSnapshots() {
    }

    /** Registers the capability and the handler that attaches it. */
    public static void register(EventBus bus) {
        CapabilityManager.INSTANCE.register(ProjectileSnapshot.class, new Storage(), ProjectileSnapshot::new);
        bus.register(new ProjectileSnapshots());
    }

    /** The snapshot of {@code entity}, or null when it is not a server-side arrow. */
    @Nullable
    public static ProjectileSnapshot of(Entity entity) {
        Capability<ProjectileSnapshot> cap = capability;
        return cap == null || !(entity instanceof EntityArrow) ? null : entity.getCapability(cap, null);
    }

    @SubscribeEvent
    public void attach(AttachCapabilitiesEvent<Entity> event) {
        Entity entity = event.getObject();
        if (entity instanceof EntityArrow && entity.world != null && !entity.world.isRemote && capability != null) {
            event.addCapability(KEY, new Provider(capability));
        }
    }

    private static final class Provider implements ICapabilitySerializable<NBTTagCompound> {

        private final Capability<ProjectileSnapshot> cap;
        private final ProjectileSnapshot snapshot = new ProjectileSnapshot();

        Provider(Capability<ProjectileSnapshot> cap) {
            this.cap = cap;
        }

        @Override
        public boolean hasCapability(Capability<?> requested, @Nullable EnumFacing facing) {
            return requested == cap;
        }

        @Override
        @Nullable
        public <T> T getCapability(Capability<T> requested, @Nullable EnumFacing facing) {
            return requested == cap ? cap.cast(snapshot) : null;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            return snapshot.write();
        }

        @Override
        public void deserializeNBT(NBTTagCompound tag) {
            snapshot.read(tag);
        }
    }

    /** Forge requires a storage; the provider above does the saving. */
    private static final class Storage implements Capability.IStorage<ProjectileSnapshot> {

        @Override
        public NBTBase writeNBT(Capability<ProjectileSnapshot> cap, ProjectileSnapshot instance, EnumFacing side) {
            return instance.write();
        }

        @Override
        public void readNBT(Capability<ProjectileSnapshot> cap, ProjectileSnapshot instance, EnumFacing side, NBTBase nbt) {
            if (nbt instanceof NBTTagCompound) {
                instance.read((NBTTagCompound) nbt);
            }
        }
    }
}
