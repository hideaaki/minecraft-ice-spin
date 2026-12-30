package id.icespin.client;

import java.util.List;

import id.icespin.IceSpin;
import id.icespin.SpinPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

public class IceSpinClient implements ClientModInitializer {
	// === Kustomisasi warna roda di sini (0xAARRGGBB) ===
	private static final int[] WARNA = {0xFF3A86FF, 0xFF00B4D8, 0xFF8338EC, 0xFF48CAE4, 0xFF023E8A, 0xFF90E0EF};
	private static final int TEPI = 0xFFFFFFFF;
	private static final int PENUNJUK = 0xFFFF3B30;
	private static final long TAHAN_HASIL_MS = 3000;

	private static List<String> nama = List.of();
	private static int pemenang;
	private static long mulaiMs, durasiMs;
	private static int segmenTerakhir = -1;

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(SpinPayload.TYPE, (payload, context) -> {
			nama = payload.duration() == 0 ? List.of() : payload.names();
			pemenang = payload.winner();
			durasiMs = payload.duration() * 50L;
			mulaiMs = Util.getMillis();
			segmenTerakhir = -1;
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> nama = List.of());
		HudElementRegistry.addLast(IceSpin.id("spinwheel"), IceSpinClient::gambar);
	}

	private static void gambar(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (nama.isEmpty()) return;
		long lewat = Util.getMillis() - mulaiMs;
		if (lewat > durasiMs + TAHAN_HASIL_MS) {
			nama = List.of();
			return;
		}

		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;
		int n = nama.size();
		int r = Math.max(40, Math.min(80, g.guiHeight() / 4));
		int cx = g.guiWidth() / 2;
		int cy = r + 24;

		// sudut putaran (satuan: 1 = satu putaran penuh), melambat di akhir
		double t = Math.min(1.0, lewat / (double) durasiMs);
		double ease = 1 - Math.pow(1 - t, 4);
		double putaran = ease * (7 - (pemenang + 0.5) / n);

		// lingkaran roda, digambar per baris
		for (int y = -r - 3; y <= r + 3; y++) {
			int awal = -r - 3;
			int warnaAwal = warnaPixel(awal, y, r, putaran, n);
			for (int x = awal + 1; x <= r + 4; x++) {
				int w = x <= r + 3 ? warnaPixel(x, y, r, putaran, n) : 0;
				if (w != warnaAwal || x == r + 4) {
					if (warnaAwal != 0) g.fill(cx + awal, cy + y, cx + x, cy + y + 1, warnaAwal);
					awal = x;
					warnaAwal = w;
				}
			}
		}

		// nama pemain, ikut berputar
		for (int i = 0; i < n; i++) {
			double sudut = ((i + 0.5) / n + putaran) * Math.PI * 2;
			String s = font.plainSubstrByWidth(nama.get(i), r - 18);
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate((float) (sudut - Math.PI / 2));
			g.text(font, s, 14, -4, 0xFFFFFFFF, true);
			g.pose().popMatrix();
		}

		// pusat dan penunjuk
		g.fill(cx - 5, cy - 5, cx + 5, cy + 5, TEPI);
		for (int i = 0; i < 10; i++) {
			g.fill(cx - (10 - i) / 2 - 1, cy - r - 8 + i, cx + (10 - i) / 2 + 1, cy - r - 7 + i, PENUNJUK);
		}

		// bunyi "tik" tiap ganti segmen
		int segmen = segmenDi(-putaran, n);
		if (t < 1 && segmen != segmenTerakhir) {
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.6F));
		}
		segmenTerakhir = segmen;

		if (t >= 1) {
			String hasil = "PEMENANG: " + nama.get(pemenang) + "!";
			int w = font.width(hasil);
			int ty = cy + r + 10;
			g.fill(cx - w / 2 - 6, ty - 4, cx + w / 2 + 6, ty + 12, 0xC0000000);
			g.text(font, hasil, cx - w / 2, ty, 0xFFFFD60A, true);
		}
	}

	private static int segmenDi(double putaran, int n) {
		double f = putaran - Math.floor(putaran);
		return Math.min(n - 1, (int) (f * n));
	}

	private static int warnaPixel(int x, int y, int r, double putaran, int n) {
		int d = x * x + y * y;
		if (d > (r + 3) * (r + 3)) return 0;
		if (d > r * r) return TEPI;
		double sudutLayar = Math.atan2(x, -y) / (Math.PI * 2); // 0 = atas, searah jarum jam
		int i = segmenDi(sudutLayar - putaran, n);
		// hindari dua segmen bersebelahan berwarna sama
		int warna = i % WARNA.length;
		if (i == n - 1 && warna == 0 && n > 1) warna = 2;
		return WARNA[warna];
	}
}
