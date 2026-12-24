package com.mamoru.limbdamage.combat;

import com.mamoru.limbdamage.LimbDamage;
import com.mamoru.limbdamage.config.LimbDamageConfig;
import com.mamoru.limbdamage.geometry.Limb;
import com.mamoru.limbdamage.item.ModItems;
import com.mamoru.limbdamage.limb.BleedingManager;
import com.mamoru.limbdamage.limb.LimbAttachments;
import com.mamoru.limbdamage.limb.LimbBleeding;
import com.mamoru.limbdamage.limb.LimbEffects;
import com.mamoru.limbdamage.limb.LimbHealth;
import com.mamoru.limbdamage.limb.LimbRegen;
import com.mamoru.limbdamage.target.HealingUsers;
import com.mamoru.limbdamage.target.HumanoidTargets;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

public final class MobLimbHealing {
   private static final TagKey<EntityType<?>> SJW_BOSSES = tag("limbdamage", "bosses");
   private static final TagKey<EntityType<?>> SJW_ELITES = tag("limbdamage", "elites");
   private static final TagKey<EntityType<?>> SENGOKU_BOSSES = tag("sengoku", "bosses");
   private static final TagKey<EntityType<?>> SENGOKU_ELITES = tag("sengoku", "elites");
   private static final double COMBAT_RANGE_SQ = 1024.0;
   private static final int OUT_OF_COMBAT_INTERVAL = 40;
   private static final Limb[] SPLINT_ORDER = new Limb[]{Limb.HEAD, Limb.LEFT_LEG, Limb.RIGHT_LEG, Limb.LEFT_ARM, Limb.RIGHT_ARM};
   private static final Map<LivingEntity, MobLimbHealing.HealState> STATES = new WeakHashMap<>();
   private static final Map<LivingEntity, ItemStack> SAVED_HAND = new WeakHashMap<>();

   private MobLimbHealing() {
   }

   public static void onEntityTick(Post event) {
      if (event.getEntity() instanceof Mob mob) {
         tick(mob);
      }
   }

   public static void tick(Mob mob) {
      if (!mob.level().isClientSide()) {
         if (!mob.isRemoved() && !mob.isDeadOrDying()) {
            if ((mob.tickCount + mob.getId()) % 10 == 0) {
               if (HumanoidTargets.isHumanoid(mob)) {
                  if (CombatHealLock.isLocked(mob)) {
                     stopTreatments(mob);
                     finishHold(mob);
                  } else {
                     long now = mob.level().getGameTime();
                     MobLimbHealing.HealState state = STATES.get(mob);
                     if (!inCombat(mob)) {
                        outOfCombat(mob, now, state);
                     } else {
                        if (state == null) {
                           state = new MobLimbHealing.HealState();
                           STATES.put(mob, state);
                        }

                        state.lastCombatTick = now;
                        if (!HealingUsers.canHealInCombat(mob)) {
                           if (mob instanceof AbstractVillager) {
                              stopTreatments(mob);
                           }

                           finishHold(mob);
                        } else {
                           MobHealPolicy.Tier tier = tierOf(mob);
                           if (!MobHealPolicy.canHeal(tier, state.uses, now, state.nextHealTick)) {
                              finishHold(mob);
                           } else {
                              if (healOnce(mob, tier)) {
                                 state.uses++;
                                 state.nextHealTick = now + MobHealPolicy.cooldownTicks(tier);
                                 state.holdUntil = now + 10L;
                              }

                              if (now < state.holdUntil) {
                                 holdDressing(mob);
                              } else {
                                 finishHold(mob);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void outOfCombat(Mob mob, long now, MobLimbHealing.HealState state) {
      if (state == null) {
         state = new MobLimbHealing.HealState();
         state.lastCombatTick = now;
         STATES.put(mob, state);
      }

      if (now - state.lastCombatTick >= 100L) {
         state.uses = 0;
      }

      if (!HealingUsers.canUseHealingItems(mob)) {
         finishHold(mob);
      } else if (now < state.nextOutOfCombatTick) {
         if (now < state.holdUntil) {
            holdDressing(mob);
         } else {
            finishHold(mob);
         }
      } else {
         if (startAllTreatments(mob)) {
            state.nextOutOfCombatTick = now + 40L;
            state.holdUntil = now + 10L;
         }

         if (now < state.holdUntil) {
            holdDressing(mob);
         } else {
            finishHold(mob);
         }
      }
   }

   private static boolean startAllTreatments(Mob mob) {
      LimbHealth health = LimbAttachments.of(mob);
      LimbBleeding bleeding = LimbAttachments.bleeding(mob);
      LimbRegen regen = LimbAttachments.regen(mob);
      boolean bodyAllowed = HealingUsers.healsBody(mob);
      boolean started = false;

      for (Limb limb : Limb.values()) {
         if (!regen.active(limb) && (limb != Limb.TORSO || bodyAllowed)) {
            if (bleeding.isBleeding(limb)) {
               BleedingManager.cure(mob, limb);
               started = true;
            }

            if (limb != Limb.TORSO && health.isBroken(limb)) {
               regen.start(limb, LimbRegen.Kind.SPLINT, health.max(limb) * LimbDamageConfig.splintHealFraction());
               started = true;
            } else {
               double missing = limb == Limb.TORSO ? mob.getMaxHealth() - mob.getHealth() : health.max(limb) - health.current(limb);
               if (missing > 0.001) {
                  regen.start(limb, LimbRegen.Kind.BANDAGE, Math.min(LimbDamageConfig.bandageHealAmount(), missing));
                  started = true;
               }
            }
         }
      }

      if (started) {
         LimbAttachments.set(mob, health);
         LimbAttachments.setRegen(mob, regen);
         LimbEffects.refresh(mob);
         holdDressing(mob);
         swing(mob);
         log(mob, "out-of-combat", "dressings", null);
      }

      return started;
   }

   private static boolean healOnce(Mob mob, MobHealPolicy.Tier tier) {
      LimbBleeding bleeding = LimbAttachments.bleeding(mob);
      LimbHealth health = LimbAttachments.of(mob);
      LimbRegen regen = LimbAttachments.regen(mob);
      Limb bleedingLimb = chooseBleedingLimb(bleeding, health, HealingUsers.healsBody(mob));
      if (bleedingLimb != null && !regen.active(bleedingLimb)) {
         useBandage(mob, bleedingLimb, health, regen);
         log(mob, tier, "bandage", bleedingLimb);
         return true;
      }

      if (MobHealPolicy.allowsSplint(tier)) {
         Limb brokenLimb = chooseBrokenLimb(health, regen);
         if (brokenLimb != null) {
            useSplint(mob, brokenLimb, health, regen);
            log(mob, tier, "splint", brokenLimb);
            return true;
         }
      }

      Limb damaged = chooseDamagedLimb(health, regen);
      if (damaged != null) {
         useBandage(mob, damaged, health, regen);
         log(mob, tier, "bandage", damaged);
         return true;
      } else {
         return false;
      }
   }

   private static Limb chooseBleedingLimb(LimbBleeding bleeding, LimbHealth health, boolean bodyAllowed) {
      Limb broken = null;

      for (Limb limb : Limb.values()) {
         if (bleeding.isBleeding(limb) && (limb != Limb.TORSO || bodyAllowed)) {
            if (limb == Limb.TORSO || !health.isBroken(limb)) {
               return limb;
            }

            if (broken == null) {
               broken = limb;
            }
         }
      }

      return broken;
   }

   private static Limb chooseBrokenLimb(LimbHealth health, LimbRegen regen) {
      for (Limb limb : SPLINT_ORDER) {
         if (health.isBroken(limb) && !regen.active(limb)) {
            return limb;
         }
      }

      return null;
   }

   private static Limb chooseDamagedLimb(LimbHealth health, LimbRegen regen) {
      for (Limb limb : Limb.values()) {
         if (limb != Limb.TORSO && !regen.active(limb) && !health.isBroken(limb) && health.current(limb) < health.max(limb)) {
            return limb;
         }
      }

      return null;
   }

   private static void useBandage(Mob mob, Limb limb, LimbHealth health, LimbRegen regen) {
      BleedingManager.cure(mob, limb);
      if (limb == Limb.TORSO) {
         if (mob.getHealth() < mob.getMaxHealth()) {
            double missing = mob.getMaxHealth() - mob.getHealth();
            regen.start(limb, LimbRegen.Kind.BANDAGE, Math.min(LimbDamageConfig.bandageHealAmount(), missing));
         }
      } else if (!health.isBroken(limb) && health.current(limb) < health.max(limb)) {
         double missing = health.max(limb) - health.current(limb);
         regen.start(limb, LimbRegen.Kind.BANDAGE, Math.min(LimbDamageConfig.bandageHealAmount(), missing));
      }

      LimbAttachments.set(mob, health);
      LimbAttachments.setRegen(mob, regen);
      LimbEffects.refresh(mob);
      holdDressing(mob);
      swing(mob);
   }

   private static void useSplint(Mob mob, Limb limb, LimbHealth health, LimbRegen regen) {
      regen.start(limb, LimbRegen.Kind.SPLINT, health.max(limb) * LimbDamageConfig.splintHealFraction());
      LimbAttachments.set(mob, health);
      LimbAttachments.setRegen(mob, regen);
      LimbEffects.refresh(mob);
      holdDressing(mob);
      swing(mob);
   }

   private static void holdDressing(Mob mob) {
      LimbRegen regen = LimbAttachments.regen(mob);
      Item item = regen.has(LimbRegen.Kind.SPLINT) ? (Item)ModItems.SPLINT.get() : (regen.has(LimbRegen.Kind.BANDAGE) ? (Item)ModItems.BANDAGE.get() : null);
      if (item == null) {
         finishHold(mob);
      } else {
         SAVED_HAND.putIfAbsent(mob, mob.getItemInHand(InteractionHand.MAIN_HAND).copy());
         if (!mob.getItemInHand(InteractionHand.MAIN_HAND).is(item)) {
            mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
         }

         if (mob.tickCount % 20 == 0) {
            swing(mob);
         }
      }
   }

   private static void finishHold(Mob mob) {
      ItemStack saved = SAVED_HAND.remove(mob);
      if (saved != null) {
         mob.setItemInHand(InteractionHand.MAIN_HAND, saved);
      }
   }

   private static boolean inCombat(Mob mob) {
      LivingEntity target = mob.getTarget();
      if (target != null && target.isAlive() && mob.distanceToSqr(target) <= 1024.0) {
         return true;
      }

      LivingEntity attacker = mob.getLastHurtByMob();
      return attacker != null && attacker.isAlive() && mob.tickCount - mob.getLastHurtByMobTimestamp() <= 100
         ? true
         : mob instanceof AbstractVillager && hasNearbyThreat(mob);
   }

   private static boolean hasNearbyThreat(Mob mob) {
      if (!(mob.level() instanceof ServerLevel level)) {
         return false;
      } else {
         if (mob.getBoundingBox() == null) {
            return false;
         }

         for (Monster monster : level.getEntitiesOfClass(Monster.class, mob.getBoundingBox().inflate(16.0))) {
            if (monster.getTarget() == mob || monster.getLastHurtByMob() == mob) {
               return true;
            }
         }

         return false;
      }
   }

   private static void stopTreatments(Mob mob) {
      LimbRegen regen = LimbAttachments.regen(mob);
      if (!regen.isEmpty()) {
         regen.clear();
         LimbAttachments.setRegen(mob, regen);
      }
   }

   private static MobHealPolicy.Tier tierOf(Entity entity) {
      boolean boss = entity.getType().is(SJW_BOSSES) || entity.getType().is(SENGOKU_BOSSES);
      boolean elite = entity.getType().is(SJW_ELITES) || entity.getType().is(SENGOKU_ELITES);
      return MobHealPolicy.tierOf(boss, elite);
   }

   private static void swing(Mob mob) {
      mob.swing(InteractionHand.MAIN_HAND);
   }

   private static void log(Mob mob, Object tier, String item, Limb limb) {
      if (Boolean.getBoolean("limbdamage.debug")) {
         LimbDamage.LOG.info("[limb-heal] {} ({}) used {} on {}", new Object[]{mob.getName().getString(), tier, item, limb == null ? "all" : limb.id()});
      }
   }

   private static TagKey<EntityType<?>> tag(String namespace, String path) {
      return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(namespace, path));
   }

   private static final class HealState {
      private int uses;
      private long nextHealTick;
      private long nextOutOfCombatTick;
      private long lastCombatTick;
      private long holdUntil;
   }
}
