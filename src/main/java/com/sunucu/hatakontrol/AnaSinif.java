package com.sunucu.hatakontrol;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.text.SimpleDateFormat;
import java.util.Date;

public final class AnaSinif extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info(">>> Gercek Sunucu Analiz Eklentisi Aktif Edildi! Raporlar toplaniyor...");
        
        // Sunucu tamamen açıldıktan 3 saniye sonra detaylı taramayı başlat
        Bukkit.getScheduler().runTaskLater(this, this::detayliSunucuTaramasiYap, 60L);
    }

    @Override
    public void onDisable() {
        getLogger().info(">>> Sunucu Analiz Eklentisi Devre Disi Birakildi.");
    }

    private void detayliSunucuTaramasiYap() {
        File raporKlasoru = new File(getDataFolder(), "GercekSunucuHatalari");
        if (!raporKlasoru.exists()) {
            raporKlasoru.mkdirs();
        }

        String zamanDamgasi = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());

        // 1. RAM SIZINTISI VE KRITIK BELLEK KONTROLÜ
        MemoryUsage heapMemory = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long kullanilanMB = heapMemory.getUsed() / (1024 * 1024);
        long maxMB = heapMemory.getMax() / (1024 * 1024);
        double ramYuzdesi = ((double) kullanilanMB / maxMB) * 100;

        if (ramYuzdesi > 80.0) {
            dosyaOlustur(raporKlasoru, "01_KRITIK_RAM_DOLULUGU_" + zamanDamgasi + ".txt",
                "=== KRITIK RAM UYARISI ===\n" +
                "Sunucu belleginin %" + String.format("%.2f", ramYuzdesi) + " kismi dolu!\n" +
                "Kullanilan: " + kullanilanMB + " MB / Toplam Max: " + maxMB + " MB\n\n" +
                "SEBEP VE COZUM:\n" +
                "- Bellek sizintisi (Memory Leak) yapan bozuk bir plugin olabilir.\n" +
                "- Dunyalarda asiri yuklu item birikmesi veya bozuk chunk'lar RAM'i sisiriyor.\n" +
                "- Tavsiye: 'spark' kullanarak hangi pluginin RAM'i somurdugunu kontrol edin.");
        }

        // 2. DÜNYALARDAKİ AŞIRI ENTITY (MOB/YARATIK) YÜKÜ TESPİTİ
        for (World world : Bukkit.getWorlds()) {
            int entitySayisi = world.getEntities().size();
            int chunkSayisi = world.getLoadedChunks().length;

            if (entitySayisi > 500) {
                dosyaOlustur(raporKlasoru, "02_ASIRI_ENTITY_YUKU_" + world.getName() + "_" + zamanDamgasi + ".txt",
                    "=== DUNYA LAG UYARISI: " + world.getName() + " ===\n" +
                    "Bu dunyada toplam " + entitySayisi + " adet aktif Entity (Mob/Item/Karatik) var!\n" +
                    "Yuklenmis Chunk Sayisi: " + chunkSayisi + "\n\n" +
                    "SEBEP VE COZUM:\n" +
                    "- Oyuncularin ciftliklerinde (farm) asiri hayvan birikmis olabilir.\n" +
                    "- Yerde temizlenmeyen binlerce drop (esya) sunucuyu ve TPS'i yerle bir ediyor.\n" +
                    "- Tavsiye: '/kill entities' veya otomatik bir clear-lag plugini ile yerdeki itemleri temizleyin.");
            }
        }

        // 3. SUNUCU TPS VE TICK GECİKME KONTROLÜ
        double[] tps = Bukkit.getTPS();
        double anlikTps = tps[0]; // Son 1 dakikalık TPS

        if (anlikTps < 18.0) {
            dosyaOlustur(raporKlasoru, "03_KRITIK_TPS_DUSUSU_" + zamanDamgasi + ".txt",
                "=== TPS COKMESI TESPIT EDILDI ===\n" +
                "Sunucunun anlik TPS degeri: " + String.format("%.2f", anlikTps) + " (Hedef: 20.0)\n\n" +
                "SEBEP VE COZUM:\n" +
                "- Sunucu ana is parcacigi (Main Thread) asiri yuk altinda ve yetisemiyor.\n" +
                "- Kotu kodlanmis bir eklenti (event veya task dongusu) sunucuyu donduruyor.\n" +
                "- Spigot/Paper ayarlarindaki hopper ve mob spawn limitleri cok yuksek.");
        }

        // 4. PAPER OPTİMİZASYON ÖNERİLERİ
        File paperYml = new File("paper-global.yml");
        if (paperYml.exists()) {
            dosyaOlustur(raporKlasoru, "04_PAPER_OPTIMIZASYON_TAVSIYESI.txt",
                "=== PAPER OPTIMIZASYON REHBERI ===\n" +
                "paper-global.yml dosyanizda sunu kesinlikle kontrol edin:\n" +
                "- 'item-despawn-rate' suresini dusurun (orn: 600 yerine 300 yapin).\n" +
                "- 'despawn-ranges' ayarlarini optimize ederek oyuncudan uzak moblarin tick atmasini engelleyin.\n" +
                "Bu ayarlar lag'i dogrudan %40 oraninda azaltir.");
        }

        getLogger().info(">>> Gercek sunucu taramasi tamamlandi! Raporlar 'plugins/GercekSunucuHataAnaliz/GercekSunucuHatalari' klasorune yazildi.");
    }

    private void dosyaOlustur(File klasor, String dosyaAdi, String icerik) {
        File dosya = new File(klasor, dosyaAdi);
        try (FileWriter writer = new FileWriter(dosya)) {
            writer.write(icerik);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
