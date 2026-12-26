# Voxel Android

Voxel’in Android istemcisi ve kablosuz klasör eşitleme araçları. Bilgisayarda Voxel açıkken uygulamada bağlantı kodunu bir defa gir. Yalnızca Voxel için ayırdığın klasöre izin ver. Birden fazla telefonu ayrı ayrı eşleştirebilirsin.

## Derleme

Android SDK 35, Build Tools 35.0.0 ve JDK 17 ile depo kökünde `bash android/build.sh` çalıştır. Çıktı `build/Voxel.apk`. Otomatik derlemede her çalıştırma geçici test imzası üretir. Farklı imzayla güncelleme yapmak için önceki sürümü kaldırıp yeniden eşleştirmen gerekir.

Cihaz anahtarlarını, imza dosyalarını ve kullanıcı içeriklerini depoya ekleme.
