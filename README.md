# Voxel Android

Android istemcisi, Voxel çalışan bilgisayara bağlanır. Sohbet, belge ekleme, dosya aktarımı ve seçili klasörün iki yönlü eşitlenmesi desteklenir. Masaüstü kaynakları [voxelai-main](https://github.com/l3thus/voxelai-main) deposundadır. Önceki PC sürüm notları bu depoda korunur.

**[Android 1.7 APK’yı indir](https://github.com/l3thus/voxelai/raw/refs/heads/main/surumler/v1.7.0/Voxel-v1.7.0.apk)** · [Tüm sürümler ve değişiklikler](CHANGELOG.md) · [SHA-256 listesi](surumler/SHA256SUMS)

## 1.7 ile neler değişti?

Otomatik eşitleme yalnızca Android’in kotasız saydığı Wi-Fi ağlarında çalışır. Mobil veride uygulama arka plana geçince bağlantı kapanır. Ön planda yaklaşık bir dakika işlem yapılmadığında bağlantı uykuya geçer. Sohbet ve elle başlatılan aktarımlar veri kullanır.

## Kurulum ve eşleştirme

1. PC’de Voxel’i ve bağlantıyı sağlayan tarayıcı sekmesini açık tut.
2. APK’yı telefona kur. Voxel’de **Cihaz ekle** ile oluşturduğun tek kullanımlık kodu Android uygulamasına gir.
3. **Aktar → Eşitleme klasörü seç** yoluyla yalnızca Voxel’e ayırdığın klasöre izin ver. Dosyalar iki yönde kopyalanır. Silmeler diğer cihaza yansımaz.

Buradaki sekiz paket, kişisel pencere başlığı çıkarıldıktan sonra aynı yayın anahtarıyla yeniden imzalandı. Özgün 1.0 ve GitHub Actions test derlemeleri farklı imza kullanır. Uygulamayı kaldırmak yerel ayarları ve eşleştirmeyi siler.

Eski APK’lar sürüm geçmişini incelemek içindir. Günlük kullanım için güncel sürümü seç. Arşiv kayıtlarının yanında o tarihteki Java kaynaklarının tamamı bulunmaz.

## Kaynaktan derleme

JDK 17, Android SDK 35 ve Build Tools 35.0.0 gerekir. Depo kökünde `bash android/build.sh` çalıştır. Çıktı `build/Voxel.apk` olur. Otomatik derlemede geçici test imzası kullanılır.

Windows betiği yerel araçları `veri/android-tools/` altında bekler. JDK klasörü `jdk-17*`, Build Tools klasörü `android-15`, platform dosyası `android-35/android.jar` olmalıdır. `android/build.ps1` kendi imza anahtarını yerelde oluşturur. Özel imza anahtarını, cihaz kayıtlarını ve kullanıcı dosyalarını depoya ekleme.

## Sürüm düzeni

Her güncelleme için `surumler/vX.Y.Z/README.md` içinde tarih, yapılan değişiklikler ve doğrulama bilgisi yer alır. Ara sürümlerde son basamak artar. Örneğin `v1.6.9` sonrasında `v1.7.0` gelir. Yeni Android paketi olmayan kayıtlarda APK bağlantısı bulunmaz.
