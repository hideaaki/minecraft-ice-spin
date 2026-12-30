package id.icespin;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BoatBreakerBow extends Item {
	private static final double JARAK = 40.0;      // jangkauan tembak (blok)
	private static final double BANTUAN_BIDIK = 0.75; // makin besar makin gampang kena

	public BoatBreakerBow(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(level instanceof ServerLevel world) || !(player instanceof ServerPlayer)) {
			return InteractionResult.SUCCESS;
		}

		Vec3 mulai = player.getEyePosition();
		Vec3 arah = player.getViewVector(1.0F);
		Vec3 akhir = world.clip(new ClipContext(mulai, mulai.add(arah.scale(JARAK)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();

		AbstractBoat target = null;
		double terdekat = Double.MAX_VALUE;
		AABB area = new AABB(mulai, akhir).inflate(2.0);
		for (AbstractBoat boat : world.getEntitiesOfClass(AbstractBoat.class, area)) {
			if (boat == player.getVehicle()) continue;
			var kena = boat.getBoundingBox().inflate(BANTUAN_BIDIK).clip(mulai, akhir);
			if (kena.isEmpty()) continue;
			double d = mulai.distanceToSqr(kena.get());
			if (d < terdekat) {
				terdekat = d;
				target = boat;
				}
		}

		// jejak panah
		Vec3 ujung = target != null ? target.position().add(0, 0.3, 0) : akhir;
		for (int i = 2; i <= 40; i++) {
			Vec3 p = mulai.lerp(ujung, i / 40.0);
			world.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW,
				SoundSource.PLAYERS, 1.0F, 0.6F);

		if (target != null) {
			world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, target.getX(), target.getY(), target.getZ(), 1, 0, 0, 0, 0);
			world.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GENERIC_EXPLODE.value(),
					SoundSource.PLAYERS, 1.0F, 1.2F);
			target.ejectPassengers();
			target.discard();
		} else {
			player.sendOverlayMessage(Component.literal("§cMeleset!"));
		}

		player.getItemInHand(hand).shrink(1); // sekali pakai, kena atau tidak
		return InteractionResult.SUCCESS;
	}
}
