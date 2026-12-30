package id.icespin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;

public final class SpinManager {
	private static final int DURASI = 140; // 7 detik (20 tick = 1 detik)

	private static UUID pemenang;
	private static int sisaTick;

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("spinwheel")
						.requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
						.then(Commands.literal("mulai")
								.executes(c -> mulai(c, semua(c), null))
								.then(Commands.argument("peserta", EntityArgument.players())
										.executes(c -> mulai(c, EntityArgument.getPlayers(c, "peserta"), null))))
						.then(Commands.literal("menang")
								.then(Commands.argument("pemenang", EntityArgument.player())
										.executes(c -> mulai(c, semua(c), EntityArgument.getPlayer(c, "pemenang")))
										.then(Commands.argument("peserta", EntityArgument.players())
												.executes(c -> mulai(c, EntityArgument.getPlayers(c, "peserta"),
														EntityArgument.getPlayer(c, "pemenang"))))))
						.then(Commands.literal("batal").executes(SpinManager::batal))));

		ServerTickEvents.END_SERVER_TICK.register(SpinManager::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> pemenang = null);
	}

	private static List<ServerPlayer> semua(CommandContext<CommandSourceStack> c) {
		return c.getSource().getServer().getPlayerList().getPlayers().stream()
				.filter(p -> !p.isSpectator()).toList();
	}

	private static int mulai(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> peserta,
			ServerPlayer dipilih) throws CommandSyntaxException {
		if (pemenang != null) {
			c.getSource().sendFailure(Component.literal("Spin masih berjalan!"));
			return 0;
		}

		List<ServerPlayer> list = new ArrayList<>(peserta);
		if (dipilih != null && !list.contains(dipilih)) list.add(dipilih);
		if (list.isEmpty()) {
			c.getSource().sendFailure(Component.literal("Tidak ada peserta."));
			return 0;
		}

		int index = dipilih != null ? list.indexOf(dipilih) : ThreadLocalRandom.current().nextInt(list.size());
		pemenang = list.get(index).getUUID();
		sisaTick = DURASI;

		List<String> names = list.stream().map(p -> p.getName().getString()).toList();
		kirim(c.getSource().getServer(), new SpinPayload(names, list.stream().map(p -> p.getUUID()).toList(), index, DURASI));
		c.getSource().sendSuccess(() -> Component.literal("Spin dimulai!"), false);
		return 1;
	}

	private static int batal(CommandContext<CommandSourceStack> c) {
		pemenang = null;
		kirim(c.getSource().getServer(), new SpinPayload(List.of(), List.of(), 0, 0));
		c.getSource().sendSuccess(() -> Component.literal("Spin dibatalkan."), false);
		return 1;
	}

	private static void kirim(MinecraftServer server, SpinPayload payload) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(p, payload);
		}
	}

	private static void tick(MinecraftServer server) {
		if (pemenang == null || --sisaTick > 0) return;

		ServerPlayer p = server.getPlayerList().getPlayer(pemenang);
		pemenang = null;
		if (p == null) return; // pemenang keluar server

		ItemStack botol = new ItemStack(IceSpin.BOTOL);
		if (!p.getInventory().add(botol)) {
			p.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(
					p.level(), p.getX(), p.getY(), p.getZ(), botol));
		}

		server.getPlayerList().broadcastSystemMessage(
				Component.literal("§6" + p.getName().getString() + " §emendapatkan Botol Tinta!"), false);
	}
}
