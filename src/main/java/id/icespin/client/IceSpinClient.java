package id.icespin.client;

import java.util.List;
import java.util.UUID;

import id.icespin.IceSpin;
import id.icespin.InkPayload;
import id.icespin.SpinPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

public class IceSpinClient implements ClientModInitializer {
	private static final int[] WARNA = {0xFF3A0CA3, 0xFF4361EE, 0xFF7209B7, 0xFF4895EF, 0xFFB5179E, 0xFF4CC9F0};
	private static final int EMAS = 0xFFFFC300, EMAS_GELAP = 0xFF9C6B00, PUTIH = 0xFFFFFFFF;
	private static final long TAHAN_HASIL_MS = 4000;
	private static final Identifier TINTA = IceSpin.id("textures/gui/tinta.png");

	private static List<String> nama = List.of();
	private static List<UUID> ids = List.of();
	private static int pemenang;
	private static long mulaiMs, durasiMs;
	private static int segmenTerakhir = -1;
	private static boolean sudahFanfare;
	private static long tintaMulai, tintaDurasi;
	private static int goyang;

	@Override
	public void onInitializeClient() {
		EntityRenderers.register(IceSpin.BOTOL_ENTITY, ThrownItemRenderer::new);

		ClientPlayNetworking.registerGlobalReceiver(SpinPayload.TYPE, (payload, context) -> {
			nama = payload.duration() == 0 ? List.of() : payload.names();
			ids = payload.ids();
			pemenang = payload.winner();
			durasiMs = payload.duration() * 50L;
			mulaiMs = Util.getMillis();
			segmenTerakhir = -1;
			sudahFanfare = false;
			if (!nama.isEmpty()) bunyi(IceSpin.MULAI, 1.0F);
		});
		ClientPlayNetworking.registerGlobalReceiver(InkPayload.TYPE, (payload, context) -> {
			tintaDurasi = payload.duration() * 50L;
			tintaMulai = Util.getMillis();
			bunyi(IceSpin.CIPRATAN, 1.0F);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			nama = List.of();
			tintaDurasi = 0;
		});
		ClientTickEvents.END_CLIENT_TICK.register(IceSpinClient::ganggu);
		HudElementRegistry.addLast(IceSpin.id("tinta"), IceSpinClient::gambarTinta);
		HudElementRegistry.addLast(IceSpin.id("spinwheel"), IceSpinClient::gambarRoda);
	}

	private static void bunyi(SoundEvent suara, float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(suara, pitch, 1.0F));
	}

	// boat oleng kiri-kanan selama kena tinta (boat dikendalikan di sisi client)
	private static void ganggu(Minecraft mc) {
		if (mc.player == null || Util.getMillis() - tintaMulai >= tintaDurasi) return;
		Entity kendaraan = mc.player.getVehicle();
		if (kendaraan instanceof AbstractBoat) {
			goyang++;
			kendaraan.setYRot(kendaraan.getYRot() + (float) (Math.sin(goyang * 0.35) * 5.0));
		}
	}

	private static void gambarTinta(GuiGraphicsExtractor g, DeltaTracker delta) {
		long lewat = Util.getMillis() - tintaMulai;
		if (lewat >= tintaDurasi) return;
		int w = g.guiWidth(), h = g.guiHeight();
		// 1,5 detik terakhir: tinta meleleh turun dari layar
		long sisa = tintaDurasi - lewat;
		double turun = sisa < 1500 ? 1 - sisa / 1500.0 : 0;
		int y = (int) (turun * turun * h * 1.6);
		g.blit(RenderPipelines.GUI_TEXTURED, TINTA, 0, y, 0, 0, w, h, w, h);
	}

	private static PlayerSkin skin(UUID id) {
		Minecraft mc = Minecraft.getInstance();
		PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
		return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
	}

	private static void gambarRoda(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (nama.isEmpty()) return;
		long lewat = Util.getMillis() - mulaiMs;
		if (lewat > durasiMs + TAHAN_HASIL_MS) {
			nama = List.of();
			return;
		}

		Font font = Minecraft.getInstance().font;
		int n = nama.size();
		int r = Math.max(60, Math.min(100, g.guiHeight() / 3));
		int cx = g.guiWidth() / 2;
		int cy = r + 20;

		double t = Math.min(1.0, lewat / (double) durasiMs);
		double ease = 1 - Math.pow(1 - t, 4);
		double putaran = ease * (8 - (pemenang + 0.5) / n);

		// bayangan, bingkai emas, dan segmen
		lingkaran(g, cx + 4, cy + 5, r + 8, 0x70000000);
		lingkaran(g, cx, cy, r + 8, EMAS_GELAP);
		lingkaran(g, cx, cy, r + 6, EMAS);
		lingkaran(g, cx, cy, r + 1, EMAS_GELAP);
		for (int y = -r; y <= r; y++) {
			int batas = (int) Math.sqrt(r * r - y * y);
			int awal = -batas;
			int warnaAwal = warnaDi(awal, y, putaran, n, t);
			for (int x = awal + 1; x <= batas + 1; x++) {
				int w = x <= batas ? warnaDi(x, y, putaran, n, t) : 0;
				if (w != warnaAwal) {
					g.fill(cx + awal, cy + y, cx + x, cy + y + 1, warnaAwal);
					awal = x;
					warnaAwal = w;
				}
			}
		}

		// lampu berkedip di bingkai
		for (int i = 0; i < 24; i++) {
			double a = i / 24.0 * Math.PI * 2;
			int lx = cx + (int) Math.round(Math.sin(a) * (r + 3.5));
			int ly = cy - (int) Math.round(Math.cos(a) * (r + 3.5));
			boolean nyala = (i + lewat / 180) % 2 == 0;
			g.fill(lx - 2, ly - 2, lx + 2, ly + 2, nyala ? PUTIH : 0xFFFF4D6D);
		}

		// kepala + nama, ikut berputar
		int kepala = n > 10 ? 10 : 16;
		for (int i = 0; i < n; i++) {
			double sudut = ((i + 0.5) / n + putaran) * Math.PI * 2;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate((float) (sudut - Math.PI / 2));
			int hx = r - kepala - 5;
			g.fill(hx - 1, -kepala / 2 - 1, hx + kepala + 1, kepala / 2 + 1, PUTIH);
			PlayerFaceExtractor.extractRenderState(g, skin(ids.get(i)), hx, -kepala / 2, kepala);
			String s = font.plainSubstrByWidth(nama.get(i), hx - 20);
			g.text(font, s, hx - 4 - font.width(s), -4, PUTIH, true);
			g.pose().popMatrix();
		}

		// poros dan jarum penunjuk
		lingkaran(g, cx, cy, 12, EMAS_GELAP);
		lingkaran(g, cx, cy, 10, EMAS);
		lingkaran(g, cx, cy, 4, PUTIH);
		for (int i = 0; i < 18; i++) {
			int s = (18 - i) / 2;
			g.fill(cx - s - 2, cy - r - 14 + i, cx + s + 2, cy - r - 13 + i, PUTIH);
			g.fill(cx - s, cy - r - 14 + i, cx + s, cy - r - 13 + i, 0xFFFF1744);
		}

		// bunyi tik, nadanya turun saat roda melambat
		int segmen = segmenDi(-putaran, n);
		if (t < 1 && segmen != segmenTerakhir) bunyi(IceSpin.TIK, (float) (1.4 - 0.5 * t));
		segmenTerakhir = segmen;

		if (t >= 1) {
			if (!sudahFanfare) {
				bunyi(IceSpin.MENANG, 1.0F);
				sudahFanfare = true;
			}
			// confetti
			long w = lewat - durasiMs;
			for (int i = 0; i < 90; i++) {
				int x = Math.floorMod(i * 7919, g.guiWidth());
				int y = (int) (w * (0.05 + (i % 7) * 0.012)) - (i * 37 % 90);
				g.fill(x, y, x + 3, y + 5, i % 2 == 0 ? EMAS : WARNA[1 + i % 5]);
			}
			String judul = "PEMENANG!";
			String siapa = nama.get(pemenang);
			int lebar = Math.max(font.width(judul), font.width(siapa)) + 56;
			int px = cx - lebar / 2, py = cy + 18;
			g.fill(px - 2, py - 2, px + lebar + 2, py + 42, EMAS);
			g.fill(px, py, px + lebar, py + 40, 0xF0120A24);
			PlayerFaceExtractor.extractRenderState(g, skin(ids.get(pemenang)), px + 4, py + 4, 32);
			g.text(font, judul, px + 44, py + 9, EMAS, true);
			g.text(font, siapa, px + 44, py + 23, PUTIH, true);
		}
	}

	private static void lingkaran(GuiGraphicsExtractor g, int cx, int cy, int r, int warna) {
		for (int y = -r; y <= r; y++) {
			int x = (int) Math.sqrt(r * r - y * y);
			g.fill(cx - x, cy + y, cx + x + 1, cy + y + 1, warna);
		}
	}

	private static int segmenDi(double putaran, int n) {
		double f = putaran - Math.floor(putaran);
		return Math.min(n - 1, (int) (f * n));
	}

	private static int warnaDi(int x, int y, double putaran, int n, double t) {
		double sudutLayar = Math.atan2(x, -y) / (Math.PI * 2);
		double p = sudutLayar - putaran;
		int i = segmenDi(p, n);
		if (n > 1) {
			double f = (p - Math.floor(p)) * n - i;
			if (f * Math.PI * 2 / n * Math.sqrt(x * x + y * y) < 1.2) return EMAS; // garis pemisah
		}
		if (t >= 1 && n > 1 && i == pemenang && Util.getMillis() / 200 % 2 == 0) return 0xFFFF9E00;
		int warna = i % WARNA.length;
		if (i == n - 1 && warna == 0 && n > 1) warna = 2;
		return WARNA[warna];
	}
}
