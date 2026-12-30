package id.icespin;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record InkPayload(int duration) implements CustomPacketPayload {
	public static final Type<InkPayload> TYPE = new Type<>(IceSpin.id("ink"));
	public static final StreamCodec<RegistryFriendlyByteBuf, InkPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, InkPayload::duration,
			InkPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
