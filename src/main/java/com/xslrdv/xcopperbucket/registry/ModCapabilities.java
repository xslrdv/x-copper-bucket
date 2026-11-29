package com.xslrdv.xcopperbucket.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;

public class ModCapabilities {

    public static void register(IEventBus bus) {
        bus.addListener(ModCapabilities::commonSetup);
        bus.addListener(ModCapabilities::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(
            Capabilities.Fluid.ITEM,
            (stack, access) -> new ResourceHandler<>() {
                @Override
                public int size() {
                    return 1;
                }

                @Override
                public FluidResource getResource(int index) {
                    return FluidResource.EMPTY;
                }

                @Override
                public long getAmountAsLong(int index) {
                    return 0;
                }

                @Override
                public long getCapacityAsLong(int index, FluidResource resource) {
                    return (resource.isEmpty() || resource.is(Fluids.WATER)) ? 1000 : 0;
                }

                @Override
                public boolean isValid(int index, FluidResource resource) {
                    return resource.is(Fluids.WATER);
                }

                @Override
                public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
                    if (index != 0 || !resource.is(Fluids.WATER) || amount < 1000) {
                        return 0;
                    }
                    if (!access.getResource().is(ModItems.COPPER_BUCKET.get()) || access.getAmount() < 1) {
                        return 0;
                    }

                    ItemResource filledBucket = ItemResource.of(ModItems.COPPER_WATER_BUCKET.get());
                    if (access.exchange(filledBucket, 1, transaction) == 1) {
                        return 1000;
                    }
                    return 0;
                }

                @Override
                public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
                    return 0;
                }
            },
            ModItems.COPPER_BUCKET.get()
        );

        event.registerItem(
            Capabilities.Fluid.ITEM,
            (stack, access) -> new ResourceHandler<>() {
                private static final FluidResource WATER_RESOURCE = FluidResource.of(Fluids.WATER);

                @Override
                public int size() {
                    return 1;
                }

                @Override
                public FluidResource getResource(int index) {
                    return WATER_RESOURCE;
                }

                @Override
                public long getAmountAsLong(int index) {
                    return 1000;
                }

                @Override
                public long getCapacityAsLong(int index, FluidResource resource) {
                    return (resource.isEmpty() || resource.is(Fluids.WATER)) ? 1000 : 0;
                }

                @Override
                public boolean isValid(int index, FluidResource resource) {
                    return resource.is(Fluids.WATER);
                }

                @Override
                public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
                    return 0;
                }

                @Override
                public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
                    if (index != 0 || !resource.is(Fluids.WATER) || amount < 1000) {
                        return 0;
                    }
                    if (!access.getResource().is(ModItems.COPPER_WATER_BUCKET.get()) || access.getAmount() < 1) {
                        return 0;
                    }

                    ItemResource emptyBucket = ItemResource.of(ModItems.COPPER_BUCKET.get());
                    if (access.exchange(emptyBucket, 1, transaction) == 1) {
                        return 1000;
                    }
                    return 0;
                }
            },
            ModItems.COPPER_WATER_BUCKET.get()
        );
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            registerCauldronInteractions();
            registerDispenserBehaviors();
        });
    }

    private static void registerCauldronInteractions() {
        // Put fluids from copper bucket to empty cauldron
        CauldronInteractions.EMPTY.put(
            ModItems.COPPER_WATER_BUCKET.get(),
            (state, level, pos, player, hand, stack) -> emptyCopperBucket(
                level, pos, player, hand, stack,
                Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3),
                SoundEvents.BUCKET_EMPTY
            )
        );
        CauldronInteractions.EMPTY.put(
            ModItems.COPPER_POWDER_SNOW_BUCKET.get(),
            (state, level, pos, player, hand, stack) -> emptyCopperBucket(
                level, pos, player, hand, stack,
                Blocks.POWDER_SNOW_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3),
                SoundEvents.BUCKET_EMPTY_POWDER_SNOW
            )
        );

        CauldronInteractions.WATER.put(
            ModItems.COPPER_BUCKET.get(),
            (state, level, pos, player, hand, stack) -> CauldronInteractions.fillBucket(
                state, level, pos, player, hand, stack,
                ModItems.COPPER_WATER_BUCKET.get().getDefaultInstance(),
                s -> s.getValue(LayeredCauldronBlock.LEVEL) == 3,
                SoundEvents.BUCKET_FILL
            )
        );
        CauldronInteractions.POWDER_SNOW.put(
            ModItems.COPPER_BUCKET.get(),
            (state, level, pos, player, hand, stack) -> CauldronInteractions.fillBucket(
                state, level, pos, player, hand, stack,
                ModItems.COPPER_POWDER_SNOW_BUCKET.get().getDefaultInstance(),
                s -> s.getValue(LayeredCauldronBlock.LEVEL) == 3,
                SoundEvents.BUCKET_FILL_POWDER_SNOW
            )
        );
    }

    private static void registerDispenserBehaviors() {
        DefaultDispenseItemBehavior emptyToCopperBucketBehavior = new DefaultDispenseItemBehavior() {
            private final DefaultDispenseItemBehavior defaultDispense = new DefaultDispenseItemBehavior();

            @Override
            public ItemStack execute(BlockSource source, ItemStack stack) {
                DispensibleContainerItem containerItem = (DispensibleContainerItem) stack.getItem();
                BlockPos targetPos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                Level level = source.level();

                if (containerItem.emptyContents(null, level, targetPos, null, stack)) {
                    containerItem.checkExtraContent(null, level, stack, targetPos);
                    return this.consumeWithRemainder(source, stack, new ItemStack(ModItems.COPPER_BUCKET.get()));
                }
                return this.defaultDispense.dispense(source, stack);
            }
        };

        DispenserBlock.registerBehavior(ModItems.COPPER_WATER_BUCKET.get(), emptyToCopperBucketBehavior);
        DispenserBlock.registerBehavior(ModItems.COPPER_POWDER_SNOW_BUCKET.get(), emptyToCopperBucketBehavior);
        DispenserBlock.registerBehavior(ModItems.COPPER_COD_BUCKET.get(), emptyToCopperBucketBehavior);
        DispenserBlock.registerBehavior(ModItems.COPPER_SALMON_BUCKET.get(), emptyToCopperBucketBehavior);
        DispenserBlock.registerBehavior(ModItems.COPPER_TROPICAL_FISH_BUCKET.get(), emptyToCopperBucketBehavior);
        DispenserBlock.registerBehavior(ModItems.COPPER_PUFFERFISH_BUCKET.get(), emptyToCopperBucketBehavior);
        DispenserBlock.registerBehavior(ModItems.COPPER_AXOLOTL_BUCKET.get(), emptyToCopperBucketBehavior);
        DispenserBlock.registerBehavior(ModItems.COPPER_TADPOLE_BUCKET.get(), emptyToCopperBucketBehavior);
        DispenserBlock.registerBehavior(ModItems.COPPER_SULFUR_CUBE_BUCKET.get(), emptyToCopperBucketBehavior);
    }

    private static InteractionResult emptyCopperBucket(
            Level level, BlockPos pos, Player player, InteractionHand hand,
            ItemStack filledStack, BlockState cauldronState, SoundEvent sound) {
        if (!level.isClientSide()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(
                filledStack, player, new ItemStack(ModItems.COPPER_BUCKET.get())
            ));
            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(filledStack.getItem()));
            level.setBlockAndUpdate(pos, cauldronState);
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
