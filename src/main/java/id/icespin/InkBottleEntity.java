package id.icespin;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class InkBottleEntity extends ThrowableItemProjectile {
	private static final int DURASI = 140;   // 7 detik
	private static final double RADIUS = 2.5; // cipratan kena pemain di sekitar titik pecah

	public InkBottleEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
		super(type, level);
	}

	public InkBottleEntity(Level level, LivingEntity owner, ItemStack stack) {
		super(IceSpin.BOTOL_ENTITY, owner, level, stack);
	}

	@Override
	protected Item getDefaultItem() {
		return IceSpin.BOTOL;
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		Entity owner = getOwner();
		if (owner != null && (entity == owner || entity == owner.getVehicle())) return false;
		return super.canHitEntity(entity);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel world) {
			world.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.0);
		}
	}

	@Override
	protected void onHit(HitResult hitResult) {
		super.onHit(hitResult);
		if (!(level() instanceof ServerLevel world) || isRemoved()) return;

		world.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.5, getZ(), 120, 1.0, 0.7, 1.0, 0.15);
		world.playSound(null, getX(), getY(), getZ(), IceSpin.CIPRATAN, SoundSource.PLAYERS, 1.5F, 1.0F);

		for (ServerPlayer p : world.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(RADIUS))) {
			if (p == getOwner() || p.isSpectator()) continue;
			p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DURASI));
			ServerPlayNetworking.send(p, new InkPayload(DURASI));
		}
		discard();
	}
}
