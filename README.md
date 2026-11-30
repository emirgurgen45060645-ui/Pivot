# Pivot

**Pivot**, Android cihazlarda dosya biçimi dönüştürme işlemlerini tamamen cihaz üzerinde, internet bağlantısı gerektirmeden gerçekleştiren bir uygulamadır. Dosyalarınız telefonunuzdan dışarı çıkmaz.

## Özellikler

| Grup | Dönüşümler |
|---|---|
| **Görsel** | JPG ↔ PNG ↔ WebP; kalite ve boyut (%) ayarı; EXIF yönü otomatik düzeltilir |
| **Görsel → PDF** | Birden çok görsel tek bir PDF'te birleştirilir (A4, görsel yönüne göre dikey/yatay) |
| **PDF → Görsel** | Her sayfa ayrı PNG / JPG / WebP dosyası olarak kaydedilir |
| **Metin** | TXT, HTML, Markdown, CSV ve JSON arasında karşılıklı dönüşüm |
| **Ses / Video** | Herhangi bir ses veya videodan MP3; herhangi bir videodan MP4 (H.264 + AAC) |

Ek olarak: lime-lacivert renk paleti, açık / koyu / sistem teması, Türkçe ve İngilizce arayüz ve her ekranın sağ üstünde kısa kullanım açıklaması (**?**).

## Kullanım

1. Ana ekrandan bir araç seçin.
2. **Dosya seç** alanına dokunup dönüştürmek istediğiniz dosyayı seçin.
3. Hedef biçimi ve gerekiyorsa kalite / boyut ayarlarını belirleyin.
4. **Dönüştür** düğmesine dokunun.

Çıktılar, cihazın **İndirilenler / Pivot** klasörüne kaydedilir. Aynı adlı bir dosya varsa üzerine yazılmaz; sistem otomatik olarak yeni bir ad verir.

### Metin dönüşümlerinin davranışı

- **CSV ↔ JSON:** JSON, nesne dizisi (`[{...}, {...}]`) olmalıdır. Tek bir nesne verilirse `key` / `value` tablosuna çevrilir. Sayılar ve `true` / `false` değerleri JSON'a doğru türde yazılır.
- **Tablo içeren biçimler (CSV, JSON ↔ HTML, Markdown):** Tablo olarak yorumlanır ve karşı biçimde tablo olarak üretilir.
- **TXT → CSV / JSON:** Her dolu satır bir kayıt olur (`text` sütunu).
- **Markdown ↔ HTML:** Başlık, kalın / italik, bağlantı, görsel, liste, alıntı, kod bloğu ve tablo desteklenir. İç içe listeler desteklenmez.
- CSV ayracı (`,` `;` veya sekme) otomatik algılanır. Dosya UTF-8 kodlamalı olmalıdır.

## Gereksinimler

- Android 10 (API 29) veya üzeri
- Derleme için: GitHub hesabı (derleme GitHub Actions üzerinde yapılır)

## Derleme (GitHub Actions)

1. Bu klasörün **tüm içeriğini** (gizli `.github` klasörü dahil) yeni bir GitHub deposuna yükleyin.
2. Depoda **Actions** sekmesini açın; `main` dalına her gönderimde **APK Derle** iş akışı kendiliğinden çalışır. Elle başlatmak için iş akışını seçip **Run workflow** düğmesini kullanın.
3. İş akışı yeşil tamamlandığında çalıştırma sayfasının altındaki **Artifacts** bölümünden **Pivot-APK** dosyasını indirin.
4. İndirilen zip içindeki `app-debug.apk` dosyasını telefona aktarıp kurun (bilinmeyen kaynaklardan kuruluma izin gerekir).

## Sorun giderme

**MP3 dönüşümü "libmp3lame" hatası veriyor.** MP3 kodlama, FFmpeg'in `libmp3lame` bileşenine bağlıdır. Kullanılan FFmpeg paketi bu bileşeni içermiyorsa `app/build.gradle.kts` dosyasındaki FFmpeg bağımlılığını, `lame` içeren bir FFmpegKit sürümüyle değiştirin.

**MP4 dönüşümü yavaş.** Video yeniden kodlama yoğun bir işlemdir; büyük dosyalarda dakikalar sürebilir. Düşük kalite seviyesi daha hızlıdır.

## Proje yapısı

```
app/src/main/java/com/pivot/app/
├── MainActivity.kt   # Gezinme, ana ekran, ayarlar ve yardım
├── Screens.kt        # Araç ekranları
├── ImageEngine.kt    # Görsel ve PDF işlemleri
├── TextConv.kt       # Metin biçimleri arası dönüştürücü
├── MediaEngine.kt    # MP3 / MP4 (FFmpeg)
├── Storage.kt        # Çıktıları İndirilenler'e kaydetme
├── Lang.kt           # Türkçe / İngilizce metinler
└── Theme.kt          # Renkler ve temalar
```

## Lisans ve üçüncü taraf bileşenler

MP3 / MP4 dönüşümü için FFmpeg tabanlı bir kütüphane kullanılır; FFmpeg bileşenleri LGPL veya (pakete bağlı olarak) GPL lisanslarına tabidir. Uygulamayı dağıtmadan önce ilgili lisans koşullarını inceleyin.
