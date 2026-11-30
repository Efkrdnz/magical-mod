package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.arcane.ArcanePlayerData;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.sword.rack.SwordRack;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class MagicalAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MagicalMod.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ArcanePlayerData>> ARCANE_DATA = ATTACHMENTS.register(
            "arcane_data",
            () -> AttachmentType.builder(ArcanePlayerData::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, ArcanePlayerData>() {
                        @Override
                        public ArcanePlayerData read(IAttachmentHolder holder, CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
                            return ArcanePlayerData.load(tag);
                        }

                        @Override
                        public CompoundTag write(ArcanePlayerData attachment, net.minecraft.core.HolderLookup.Provider provider) {
                            return attachment.save();
                        }
                    })
                    .copyHandler((attachment, holder, provider) -> attachment.copy())
                    .copyOnDeath()
                    .build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerMagicState>> MAGIC_STATE = ATTACHMENTS.register(
            "magic_state",
            () -> AttachmentType.builder(PlayerMagicState::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, PlayerMagicState>() {
                        @Override
                        public PlayerMagicState read(IAttachmentHolder holder, CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
                            return PlayerMagicState.load(tag);
                        }

                        @Override
                        public CompoundTag write(PlayerMagicState attachment, net.minecraft.core.HolderLookup.Provider provider) {
                            return attachment.save();
                        }
                    })
                    .copyHandler((attachment, holder, provider) -> attachment.copy())
                    .copyOnDeath()
                    .build());

    /**
     * The weapons a sword wielder racks. Real items, so it is saved with the registry they need,
     * kept on death, and never part of the magic state - a reset rebuilds that and must not
     * take anybody's swords with it. See {@code SwordRack}.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SwordRack>> SWORD_RACK = ATTACHMENTS.register(
            "sword_rack",
            () -> AttachmentType.builder(SwordRack::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, SwordRack>() {
                        @Override
                        public SwordRack read(IAttachmentHolder holder, CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
                            return SwordRack.load(tag, provider);
                        }

                        @Override
                        public CompoundTag write(SwordRack attachment, net.minecraft.core.HolderLookup.Provider provider) {
                            return attachment.save(provider);
                        }
                    })
                    .copyHandler((attachment, holder, provider) -> attachment.copy())
                    .copyOnDeath()
                    .build());

    /** The storage behind a Rend slit. Real items, saved as the rack is and kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.efkrdnz.magical.magic.SpaceArsenalStorage>> SPACE_RIFT = ATTACHMENTS.register(
            "space_rift",
            () -> AttachmentType.builder(com.efkrdnz.magical.magic.SpaceArsenalStorage::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, com.efkrdnz.magical.magic.SpaceArsenalStorage>() {
                        @Override
                        public com.efkrdnz.magical.magic.SpaceArsenalStorage read(IAttachmentHolder holder, CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
                            return com.efkrdnz.magical.magic.SpaceArsenalStorage.load(tag, provider);
                        }

                        @Override
                        public CompoundTag write(com.efkrdnz.magical.magic.SpaceArsenalStorage attachment, net.minecraft.core.HolderLookup.Provider provider) {
                            return attachment.save(provider);
                        }
                    })
                    .copyHandler((attachment, holder, provider) -> attachment.copy())
                    .copyOnDeath()
                    .build());

    /** What the Rend hands' public slit opens on: the wielder's, though anybody may reach into it. Kept apart from {@link #SPACE_RIFT}. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.efkrdnz.magical.magic.SpaceArsenalStorage>> SPACE_RIFT_SHARED = ATTACHMENTS.register(
            "space_rift_shared",
            () -> AttachmentType.builder(com.efkrdnz.magical.magic.SpaceArsenalStorage::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, com.efkrdnz.magical.magic.SpaceArsenalStorage>() {
                        @Override
                        public com.efkrdnz.magical.magic.SpaceArsenalStorage read(IAttachmentHolder holder, CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
                            return com.efkrdnz.magical.magic.SpaceArsenalStorage.load(tag, provider);
                        }

                        @Override
                        public CompoundTag write(com.efkrdnz.magical.magic.SpaceArsenalStorage attachment, net.minecraft.core.HolderLookup.Provider provider) {
                            return attachment.save(provider);
                        }
                    })
                    .copyHandler((attachment, holder, provider) -> attachment.copy())
                    .copyOnDeath()
                    .build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.efkrdnz.magical.magic.mind.DreamReturn>> DREAM_RETURN = ATTACHMENTS.register(
            "dream_return",
            () -> AttachmentType.builder(com.efkrdnz.magical.magic.mind.DreamReturn::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, com.efkrdnz.magical.magic.mind.DreamReturn>() {
                        @Override
                        public com.efkrdnz.magical.magic.mind.DreamReturn read(IAttachmentHolder holder, CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
                            return com.efkrdnz.magical.magic.mind.DreamReturn.load(tag);
                        }

                        @Override
                        public CompoundTag write(com.efkrdnz.magical.magic.mind.DreamReturn attachment, net.minecraft.core.HolderLookup.Provider provider) {
                            return attachment.save();
                        }
                    })
                    .build());

    /**
     * Where a player stood when the Lacuna's globe took them, saved with them, so one the server
     * loses track of inside it (a logout, a crash) comes back whole at that spot rather than in
     * ground that has since been given back. Not copied on death: a respawn is already elsewhere.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.efkrdnz.magical.magic.mind.DreamReturn>> LACUNA_RETURN = ATTACHMENTS.register(
            "lacuna_return",
            () -> AttachmentType.builder(com.efkrdnz.magical.magic.mind.DreamReturn::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, com.efkrdnz.magical.magic.mind.DreamReturn>() {
                        @Override
                        public com.efkrdnz.magical.magic.mind.DreamReturn read(IAttachmentHolder holder, CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
                            return com.efkrdnz.magical.magic.mind.DreamReturn.load(tag);
                        }

                        @Override
                        public CompoundTag write(com.efkrdnz.magical.magic.mind.DreamReturn attachment, net.minecraft.core.HolderLookup.Provider provider) {
                            return attachment.save();
                        }
                    })
                    .build());

    /** Skill-applied combat statuses on any living entity; transient (never serialized). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.efkrdnz.magical.magic.status.MagicStatusData>> MAGIC_STATUS = ATTACHMENTS.register(
            "magic_status",
            () -> AttachmentType.builder(com.efkrdnz.magical.magic.status.MagicStatusData::new).build());

    private MagicalAttachments() {}

    public static void register(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
    }
}
