# NeonEdge PvP (Fabric, Minecraft 1.21.11)

Client mod kosmetik untuk PvP: Texture Manager, tampilan senjata, kill effects, dan GUI dark futuristic.
Semua berjalan di client. Mod ini tidak mengirim paket, tidak mengubah jangkauan/damage, dan tidak membidik atau mengotomatisasi input.
Boleh dipakai di server mana pun yang mengizinkan client mod kosmetik.

## Instalasi
1. Pasang Java 21 dan Fabric Loader (>= 0.18.1) untuk Minecraft 1.21.11.
2. Taruh `neonedge-1.0.0.jar` dan Fabric API (1.21.11) di folder `mods`.
3. Jalankan game, tekan **Right Shift** untuk membuka menu (tombol bisa diganti di Options > Controls > NeonEdge PvP).

## Compile
```
./gradlew build          # hasil: build/libs/neonedge-1.0.0.jar
./gradlew runClient      # jalankan game untuk uji
./gradlew coreTest       # tes logika inti
```
Butuh JDK 21 dan internet (Gradle mengunduh Minecraft dan mappings).
Tes logika inti tanpa Gradle: `scripts/test-core.sh /path/gson.jar [folder-render]`.
Versi di `gradle.properties` bisa dicek ulang di https://fabricmc.net/develop/ bila build gagal resolve.

## Cara pakai
- **Texture Manager**: pilih item, aktifkan, pilih pack bawaan (Neon, Frost, Crimson, Void, Gold, Futuristic, Runic) atau PNG sendiri
  (taruh di `config/neonedge/textures/`, atau seret file ke jendela game). Preview Asli vs Hasil tampil langsung.
  Klik **Terapkan**: mod membuat resource pack `resourcepacks/NeonEdge-Generated` dan me-reload resource tanpa restart.
- **Weapon Customization**: desain siap pakai, model sword pendek/panjang/panjang bebas, Crystal 3D, glow, ukuran/tinggi di tangan,
  dan animasi ayunan (Spin, Slash, Thrust, Pulse). Ukuran dan animasi langsung aktif tanpa Terapkan; model dan texture perlu Terapkan.
- **Kill Effects**: 10 efek, warna/intensitas/durasi per efek, tombol Test, combo, kill counter dan HUD.
- **Sound Settings**: suara bawaan, suara vanilla, atau `.ogg` sendiri di `config/neonedge/sounds/`.
- **Performance**: preset Low/Medium/High mengatur kepadatan, batas partikel per tick, dan jarak efek.
- **Configurations**: save/load/reset, export/import, banyak profil.

## Struktur
```
src/main/java/dev/neonedge/
  core/        logika murni (tanpa Minecraft, bisa dites): config, texture, effect, gui
  mc/          adapter Minecraft/Fabric: layar, input, partikel, suara, deteksi kill, mixin
src/main/resources/  fabric.mod.json, mixins, bahasa, suara, preset
tools/generate_assets.py   membuat ulang suara dan gambar bawaan
src/test/    tes logika inti
```
Menambah item: tambahkan satu baris di `core/texture/ItemCatalog.java`.
Menambah efek: tambah nilai di `KillEffectType` dan bentuknya di `EffectShapes`.

## Batasan yang perlu diketahui
- Kill terdeteksi di client dari status entitas: kamu baru memukulnya, atau damage terakhirnya dari kamu, atau ia mati dekat anchor yang kamu pakai. Pada server dengan anti-cheat/plugin yang menyembunyikan data damage, kill bisa tidak terdeteksi.
- Crystal 3D hanya mengubah item di tangan/inventory; crystal yang sudah diletakkan hanya berganti texture.
- Texture entity (armor dipakai, shield, elytra, trident) tidak bisa dianimasikan (batasan Minecraft).
- Ukuran/animasi tangan hanya tampilan first-person milikmu.
