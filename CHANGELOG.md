# Voxel sürüm geçmişi

Sürümler yeniden eskiye sıralanır. Tarihler geliştirme ve test günlerini gösterir. Geçmiş kayıtlar sonradan derlendiği için GitHub işlem tarihleri farklı olabilir. APK’lar, kişisel pencere başlığı temizlenip yeniden imzalanmış arşiv kopyalarıdır. Çalıştırılabilir kod ve Android sürüm numaraları özgün paketlerle aynıdır. Arşiv kayıtları her tarihe ait Java kaynak kodunun eksiksiz bir kopyasını içermez.

| Sürüm | Tarih | Değişiklik | Android |
| --- | --- | --- | --- |
| [v1.7.0](surumler/v1.7.0/) | 28.12.2026 | Mobil veri tasarrufu ve PDF tarama döngüsünün giderilmesi | [1.7 APK](surumler/v1.7.0/Voxel-v1.7.0.apk) |
| [v1.6.9](surumler/v1.6.9/) | 28.12.2026 | Mevcut ekleri seçme ve Android ile otomatik eşitleme | — |
| [v1.6.8](surumler/v1.6.8/) | 28.12.2026 | PDF okuma, arama ve rapor oluşturma | — |
| [v1.6.7](surumler/v1.6.7/) | 28.12.2026 | Kesintiden sonra göreve devam | — |
| [v1.6.6](surumler/v1.6.6/) | 28.12.2026 | Eksik testleri tamamlama | — |
| [v1.6.5](surumler/v1.6.5/) | 28.12.2026 | Sonuçlara göre güncellenen görev planı | — |
| [v1.6.4](surumler/v1.6.4/) | 28.12.2026 | Hata düzeltme ve aynı testi tekrarlama | — |
| [v1.6.3](surumler/v1.6.3/) | 28.12.2026 | Yerel 9B eğitimi ve model seçimi | — |
| [v1.6.2](surumler/v1.6.2/) | 28.12.2026 | İlk 48 doğrulanmış alıştırma | — |
| [v1.6.1](surumler/v1.6.1/) | 28.12.2026 | Görev hafızası ve eğitim kayıtları | — |
| [v1.6.0](surumler/v1.6.0/) | 27.12.2026 | Teslim doğrulaması ve arka planda alma | [1.6 APK](surumler/v1.6.0/Voxel-v1.6.0.apk) |
| [v1.5.0](surumler/v1.5.0/) | 26.12.2026 | Doğrudan dosya seçimi | [1.5 APK](surumler/v1.5.0/Voxel-v1.5.0.apk) |
| [v1.4.0](surumler/v1.4.0/) | 26.12.2026 | Dokunmatik arayüz ve medya araçları | [1.4 APK](surumler/v1.4.0/Voxel-v1.4.0.apk) |
| [v1.3.0](surumler/v1.3.0/) | 26.12.2026 | Sohbet ekleri ve farklı kaydetme | [1.3 APK](surumler/v1.3.0/Voxel-v1.3.0.apk) |
| [v1.2.0](surumler/v1.2.0/) | 26.12.2026 | Ağ geçişi ve ekran klavyesi | [1.2 APK](surumler/v1.2.0/Voxel-v1.2.0.apk) |
| [v1.1.1](surumler/v1.1.1/) | 26.12.2026 | Masaüstü penceresinin düzgün kapanması | — |
| [v1.1.0](surumler/v1.1.0/) | 26.12.2026 | Telefonda iki yönlü aktarım | [1.1 APK](surumler/v1.1.0/Voxel-v1.1.0.apk) |
| [v1.0.0](surumler/v1.0.0/) | 26.12.2026 | QR ile eşleşme ve kablosuz paylaşım | [1.0 APK](surumler/v1.0.0/Voxel-v1.0.0.apk) |

## v1.7.0 · Mobil veri tasarrufu ve PDF tarama döngüsünün giderilmesi

28.12.2026

- Android’de otomatik eşitleme yalnızca kotasız Wi-Fi ağında çalışıyor. Mobil veride uygulama arka plana geçtiğinde bağlantı kapanıyor. Boşta yaklaşık bir dakika sonra uykuya geçiyor. Elle aktarım yapılabiliyor.
- Yinelenen PDF taramaları durduruluyor. İlk okuma en fazla 24 sayfa ve 12.000 karakter içeriyor. Arama ve sayfa okuma adımları altıyla sınırlandı. PDF kaydedildiğinde dosya adı hemen bildiriliyor.
- Coder düşünme bütçesi azaltıldı. Uzun devam ifadeleri ve basit saat hesapları için düzeltmeler yapıldı.
- 140 Python testi ve üç JavaScript paketi geçti. Gerçek 9B modelle uzun PDF araması, PDF oluşturma, kod onarımı ve iki test, kayıt ve geri alma doğrulandı. Mobil veri simülasyonunda otomatik ağ isteği görülmedi. Gerçek cihazdaki veri tüketimi henüz ölçülmedi.

## v1.6.9 · Mevcut ekleri seçme ve Android ile otomatik eşitleme

28.12.2026

- PC’de + düğmesi önce mevcut ekleri gösteriyor. Aynı içerik için yeni kopya yerine mevcut dosya öneriliyor. Aynı isimli farklı içerikler korunuyor.
- Önce elle telefona gönderme eklendi. Ardından seçilen ekler eşleşmiş Android cihazının paylaşım klasörüne bağlandı. Kart ve video oluşturma düğmeleri kaldırıldı.
- Dosya aktarımı, kopuş ve yeniden bağlantı Edge’de sınandı. .NET, Unity EditMode ve PlayMode testleri geçti.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.8 · PDF okuma, arama ve rapor oluşturma

28.12.2026

- Sohbete sayfa okuma, belge içinde metin arama, kelime sayımı ve kaynak sayfalarıyla analiz eklendi.
- Türkçe başlıklar ve madde işaretleriyle yeni PDF oluşturulabiliyor. Kayıt sonucu denetleniyor. Görüntü tabanlı belgeler için otomatik OCR yok.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.7 · Kesintiden sonra göreve devam

28.12.2026

- Modelin yanıt sınırında görev kısa bir özetle bir kez daha deneniyor. Model erişim hatası veya elle durdurma sonrasında aynı sohbet ve modda devam edilebiliyor.
- Başarısız düzenlemeler için ilgili satırlar gösteriliyor. Reddedilen izinler atlanmıyor. Geçici görev kaydı uygulama kapatılınca siliniyor.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.6 · Eksik testleri tamamlama

28.12.2026

- Grup halinde istenen Python testlerinden sonra okunmamış testlerin de aynı izinlerle çalıştırılması sağlandı. Değişmiş dosyalara ait sonuçlar geçersiz sayılıyor.
- Tekrarlanan arama ve okumalarda farklı bir adıma geçme yönlendirmesi eklendi.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.5 · Sonuçlara göre güncellenen görev planı

28.12.2026

- İstekte açıkça belirtilen dosyalar ve Python testleri izleniyor. Kayıt sonrası eski test sonuçları temizleniyor ve eksik adımlar plana ekleniyor.
- Toplu testlerde erken bitirme ve son başarıyla önceki başarısızlıkları gizleme sorunları düzeltildi.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.4 · Hata düzeltme ve aynı testi tekrarlama

28.12.2026

- Model erken bitirirse Voxel değişmeyen doğrulama testini yeniden çalıştırabiliyor. Tekrarlayan hatalarda önceki deneme ve ilgili proje satırı modele gösteriliyor.
- Boş testler ve eski Unity raporları başarı sayılmıyor. İki düzeltmeden sonra kalan iş aynı oturumda sürdürülebiliyor.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.3 · Yerel 9B eğitimi ve model seçimi

28.12.2026

- Alıştırma sayısı 96’ya, kontrol sayısı 319’a çıktı. 77 eğitim ve 19 sınama görevi ayrıldı. Gerçek .NET ve Unity EditMode ile PlayMode sınamaları eklendi.
- Yerel LoRA denemesinde kayıp azaldı ancak çalışan çözüm sayısı 11/19’dan 10/19’a geriledi. Önceki Coder modeli geri yüklendi. Yeni adayların seçiminde işlev testi zorunlu hale getirildi.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.2 · İlk 48 doğrulanmış alıştırma

28.12.2026

- Python, JavaScript, C# ve Unity C# için 48 görevde 169 kontrol uygulandı. İlk sürümlerde başarısız olan 87 kontrol düzeltmeden sonra geçti.
- 38 eğitim ve 10 sınama görevi ayrıldı. Alıştırmalar kişisel kayıtlardan ayrı tutuluyor.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.1 · Görev hafızası ve eğitim kayıtları

28.12.2026

- Proje bazlı otomatik kayıt, elle düzeltme ve örnekleri silmeden eğitim dışında tutma eklendi. Geri alınan değişiklikler eğitimden çıkarılıyor.
- Birden fazla kaynak dosyasındaki düzeltmeler test kanıtıyla ilişkilendiriliyor. Eğitim paketini hazırlama ve GPU karşılaştırması ayrı işlemlere ayrıldı.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.6.0 · Teslim doğrulaması ve arka planda alma

27.12.2026

- Android, dosyanın son kopyasını yeniden okuyup boyut ve içerik özetini karşılaştırıyor. Başarılı teslim PC’ye bildiriliyor.
- Eşleşen bilgisayardaki bekleyen aktarımları arka planda kontrol etme seçeneği ve bağlantı bildirimi eklendi. Bu sürümün tarihi saklanan Android derlemesine dayanıyor.

## v1.5.0 · Doğrudan dosya seçimi

26.12.2026

- Sohbetteki + düğmesi cihazdan dosya seçiyor. Proje dosyaları ayrı listeleniyor. Ekler parçalar halinde aktarılıyor.
- PDF, Office, OpenDocument, EPUB, görsel, metin ve ZIP içerik listesi desteklendi. Belge sınırı 50 MB, video sınırı 2 GB. Uzun içerikler kısaltılabilir.
- Android güncellemesi gerçek cihazda kuruldu. Seçilen PDF’nin PC’ye ulaşan kopyası doğrulandı. 51 Python testi, üç JavaScript paketi ve Edge üzerinden gerçek WebRTC aktarımı geçti.

## v1.4.0 · Dokunmatik arayüz ve medya araçları

26.12.2026

- Sohbet sırasında alt menü kalabalığı ve klavye boşluğu giderildi. Dokunma efektleri sadeleştirildi.
- PC’de PDF ve Office okuma, görsel kart üretme, videodan kare alma, kesme ve kırpma araçları eklendi. Yetkili telefon için PC komutları ve onay akışı düzenlendi.
- Yerel model ile sıralama, dosyaya kayıt, kod düzeltme, gerçek Python testi ve geri alma sınandı.

## v1.3.0 · Sohbet ekleri ve farklı kaydetme

26.12.2026

- Aktarılan belgeler sohbet isteğine eklenebiliyor. Android’de indirilen bir dosya için ayrı kayıt konumu seçme desteği eklendi.
- İndirilen dosyayı ayrı kaydetme ve eşitleme klasörüne yazma işlemleri birbirinden ayrıldı.

## v1.2.0 · Ağ geçişi ve ekran klavyesi

26.12.2026

- Klavye açıldığında ileti alanının görünür kalması sağlandı. Aynı mesajları her durum sorgusunda tekrar taşıma gereksinimi azaltıldı.
- Telefonda Wi-Fi, mobil veri ve yeniden Wi-Fi geçişinde yanıt alındı. Klavye görünürlüğü doğrulandı.

## v1.1.1 · Masaüstü penceresinin düzgün kapanması

26.12.2026

- Mini pencere ana iş parçacığında açılıp kapanıyor. Uygulamadan çıkış ve Ctrl+C sırasında oluşan Tk uyarısı giderildi.
- Mini pencere hiç açılmadan çıkış da sınandı. 42 Python testi geçti.

Bu güncellemede yeni Android paketi üretilmedi.

## v1.1.0 · Telefonda iki yönlü aktarım

26.12.2026

- Android dosya işlemleri arka plana taşındı. Klasör geçmişleri ayrıldı. Uygulamalar açıkken kesilen aktarımın devam etmesi sağlandı.
- Bağlantı durumu simgede gösteriliyor. Assistant eşitlenen dosyaları listeleyebiliyor. Coder ilgili proje dosyalarını öne çıkarıyor ve istenen test için çalışma sonucu arıyor.
- Gerçek telefona gönderilen dosyanın yeni adı PC’ye yansıdı. İki taraftaki içerik doğrulandı. 41 Python testi ve üç JavaScript paketi geçti.

## v1.0.0 · QR ile eşleşme ve kablosuz paylaşım

26.12.2026

- Tek kullanımlık kodla eşleşme, kalıcı bağlantı ve birden fazla cihaz desteği eklendi. Ağ değişince istemci bağlantıyı yeniden kurmayı deniyor.
- Android’de seçilen klasör iki yönde eşitleniyor. Yeniden adlandırmalar izleniyor. Silmeler diğer cihaza aktarılmıyor.
- PC’de Assistant ve Coder seçimi, mini pencere, okuma konumunu koruma ve Windows sağ tıkla gönderme eklendi.
- İlk Android paketi GitHub Actions’da derlendi. Arşivdeki 1.0, bağlantı ve klasör izni düzeltmelerini içeren [doğrulanmış derlemeden](https://github.com/l3thus/voxelai/actions/runs/51973592784) alındı.
