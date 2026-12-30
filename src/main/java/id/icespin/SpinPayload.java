package id.icespin;

import java.util.List;
import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** duration = 0 berarti spin dibatalkan. */
public record SpinPayload(List<String> names, List<UUID> ids, int winner, int duration) implements CustomPacketPayload {
	public static final Type<SpinPayload> TYPE = new Type<>(IceSpin.id("spin"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SpinPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SpinPayload::names,
			UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), SpinPayload::ids,
			ByteBufCodecs.VAR_INT, SpinPayload::winner,
			ByteBufCodecs.VAR_INT, SpinPayload::duration,
			SpinPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
