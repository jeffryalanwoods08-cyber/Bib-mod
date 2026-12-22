package com.bibmod.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BibEntity extends TamableAnimal {
    // 0 = ничего, 1 = сальто назад, 2 = нелепый танец
    private static final EntityDataAccessor<Integer> TRICK_STATE =
            SynchedEntityData.defineId(BibEntity.class, EntityDataSerializers.INT);

    private final List<ItemStack> savedInventory = new ArrayList<>();
    private int ownerIdleTicks = 0;
    private int trickTimer = 0;
    private double lastOwnerX, lastOwnerY, lastOwnerZ;

    public BibEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(TRICK_STATE, 0);
    }

    public int getTrickState() {
        return this.entityData.get(TRICK_STATE);
    }

    public void setTrickState(int state) {
        this.entityData.set(TRICK_STATE, state);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.15D, 3.0F, 1.5F, false));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            // Автоматически привязывается к ближайшему игроку, если ещё ничей
            if (!this.isTame()) {
                Player nearest = this.level().getNearestPlayer(this, 10.0D);
                if (nearest != null) {
                    this.tame(nearest);
                }
            }

            if (this.getOwner() instanceof Player owner) {
                // Проверка, стоит ли игрок на месте
                double distMoved = Math.abs(owner.getX() - lastOwnerX)
                        + Math.abs(owner.getY() - lastOwnerY)
                        + Math.abs(owner.getZ() - lastOwnerZ);
                lastOwnerX = owner.getX();
                lastOwnerY = owner.getY();
                lastOwnerZ = owner.getZ();

                if (distMoved < 0.01D && this.distanceTo(owner) < 5.0D) {
                    ownerIdleTicks++;
                    // Если игрок стоит 4 секунды (80 тиков), запускаем трюк
                    if (ownerIdleTicks > 80 && getTrickState() == 0) {
                        int randomTrick = this.random.nextBoolean() ? 1 : 2;
                        setTrickState(randomTrick);
                        trickTimer = (randomTrick == 1) ? 20 : 60; // Сальто быстрее, танец дольше
                    }
                } else {
                    ownerIdleTicks = 0;
                    if (getTrickState() != 0) {
                        setTrickState(0);
                    }
                }

                if (trickTimer > 0) {
                    trickTimer--;
                    if (trickTimer == 0) {
                        setTrickState(0);
                    }
                }

                // Радар опасности: предупреждает писком, если рядом монстр (или Джефф)
                if (this.tickCount % 30 == 0) {
                    List<Monster> threats = this.level().getEntitiesOfClass(
                            Monster.class, this.getBoundingBox().inflate(18.0D));
                    if (!threats.isEmpty()) {
                        this.jumpControl.jump();
                        this.playSound(SoundEvents.NOTE_BLOCK_CHIME.get(), 0.7F, 1.8F);
                    }
                }
            }
        }
    }

    // Биб неуязвим для обычного урона, чтобы его случайно не убили при спасении вещей
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.isCreativePlayer()) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && this.isOwnedBy(player)) {
            // По клику ПКМ Биб тоже может сделать сальто по просьбе!
            setTrickState(1);
            trickTimer = 20;
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.5F);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    public void storePlayerItems(List<ItemStack> items) {
        savedInventory.clear();
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                savedInventory.add(stack.copy());
            }
        }
    }

    public boolean hasSavedItems() {
        return !savedInventory.isEmpty();
    }

    public void deliverItemsTo(Player player) {
        if (savedInventory.isEmpty()) return;
        this.teleportTo(player.getX(), player.getY(), player.getZ());
        for (ItemStack stack : savedInventory) {
            ItemEntity drop = new ItemEntity(this.level(), player.getX(), player.getY() + 0.5D, player.getZ(), stack);
            drop.setNoPickUpDelay();
            this.level().addFreshEntity(drop);
        }
        savedInventory.clear();
        this.playSound(SoundEvents.PLAYER_LEVELUP, 0.8F, 1.6F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (ItemStack stack : savedInventory) {
            list.add(stack.save(new CompoundTag()));
        }
        tag.put("BibSavedItems", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        savedInventory.clear();
        if (tag.contains("BibSavedItems")) {
            ListTag list = tag.getList("BibSavedItems", 10);
            for (int i = 0; i < list.size(); i++) {
                savedInventory.add(ItemStack.of(list.getCompound(i)));
            }
        }
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }
}
