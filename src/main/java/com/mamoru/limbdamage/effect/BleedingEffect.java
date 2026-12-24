package com.mamoru.limbdamage.effect;

import com.mamoru.limbdamage.config.LimbDamageConfig;
import com.mamoru.limbdamage.damage.BleedingDamage;
import java.lang.reflect.Method;
import java.util.Set;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.EffectCure;
import org.joml.Vector3f;

public final class BleedingEffect extends MobEffect {
   private static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.55F, 0.04F, 0.04F), 0.85F);
   // Sengoku Jidai mobs parry through their WeaponBlockGoal, not through vanilla isBlocking(). The class is looked up
   // lazily and reflectively so that limbdamage still loads and works when sengoku is not installed.
   private static final String WEAPON_BLOCK_GOAL = "com.shioh.sengoku.entity.ai.WeaponBlockGoal";
   private static final String IS_CURRENTLY_BLOCKING = "isCurrentlyBlocking";
   private static volatile Method sengokuBlockCheck;
   private static volatile boolean sengokuBlockCheckResolved;

   public BleedingEffect() {
      super(MobEffectCategory.HARMFUL, 9109504);
   }

   public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
      int interval = Math.max(1, LimbDamageConfig.bleedingIntervalTicks());
      return duration % interval == 0;
   }

   public boolean applyEffectTick(LivingEntity entity, int amplifier) {
      if (entity.level().isClientSide()) {
         return true;
      }

      double amount = LimbDamageConfig.bleedingDamage(amplifier + 1);
      if (amount > 0.0) {
         // A parry (vanilla shield block or a Sengoku weapon block) must not cancel the bleeding tick. The mob's
         // hurt() refuses the damage while it blocks, so the bleed goes straight to health here: no hurt() call,
         // hence no posture damage, no knockback and no hurt cooldown. The death handling is the same as before.
         if (entity.isBlocking() || isSengokuParrying(entity)) {
            float next = (float)Math.max(0.0, entity.getHealth() - amount);
            entity.setHealth(next);
            if (next <= 0.0F) {
               entity.die(entity.damageSources().source(BleedingDamage.TYPE));
            }
         } else {
            entity.hurt(entity.damageSources().source(BleedingDamage.TYPE), (float)amount);
         }
      }

      if (entity.level() instanceof ServerLevel server) {
         server.sendParticles(BLOOD_DUST, entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(), 3, 0.25, 0.35, 0.25, 0.0);
      }

      return true;
   }

   private static boolean isSengokuParrying(LivingEntity entity) {
      if (!(entity instanceof Mob mob)) {
         return false;
      }

      Method check = sengokuBlockCheck;
      if (!sengokuBlockCheckResolved) {
         check = resolveSengokuBlockCheck();
      }

      if (check == null) {
         return false;
      }

      try {
         return Boolean.TRUE.equals(check.invoke(null, mob));
      } catch (Throwable ignored) {
         return false;
      }
   }

   private static synchronized Method resolveSengokuBlockCheck() {
      if (!sengokuBlockCheckResolved) {
         try {
            Class<?> goal = loadWeaponBlockGoal();
            sengokuBlockCheck = goal.getMethod(IS_CURRENTLY_BLOCKING, Mob.class);
         } catch (Throwable ignored) {
            sengokuBlockCheck = null;
         }

         sengokuBlockCheckResolved = true;
      }

      return sengokuBlockCheck;
   }

   private static Class<?> loadWeaponBlockGoal() throws ClassNotFoundException {
      ClassLoader own = BleedingEffect.class.getClassLoader();

      try {
         return Class.forName(WEAPON_BLOCK_GOAL, false, own);
      } catch (ClassNotFoundException first) {
         ClassLoader context = Thread.currentThread().getContextClassLoader();
         if (context != null && context != own) {
            return Class.forName(WEAPON_BLOCK_GOAL, false, context);
         }

         throw first;
      }
   }

   public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effectInstance) {
   }
}
