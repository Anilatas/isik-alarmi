# Işık Alarmı (prototip)

Alarmı kapatmak için ortam ışığının belirlenen eşiğin üstünde **30 saniye kesintisiz** kalması gerekir.
Işık eşiğin altına düşerse sayaç sıfırlanır. Zor bir çarpma sorusuyla "Acil kapat" yolu da var.

## APK elde etmenin yolları
**A) Bilgisayarsız, GitHub ile:** Klasörü yeni bir GitHub deposuna yükle (Add file > Upload files, `.github` klasörü dahil).
Depoda *Actions > APK derle > Run workflow* de. Bitince çalışmanın sayfasının altındaki **IsikAlarm-apk** dosyasını indir,
içinden çıkan `app-debug.apk`'yı telefonda aç ("bilinmeyen kaynaklardan yükle" izni gerekir).

**B) Android Studio ile:** Projeyi aç, *Build > Build Bundle(s) / APK(s) > Build APK(s)*. APK `app/build/outputs/apk/debug/` içinde çıkar.

## Çalıştırma
1. Android Studio'da **Open** ile bu klasörü aç (Gradle sync kendiliğinden yapılır).
2. Gerçek bir telefonda çalıştır. Emülatörde ışık sensörü: Extended controls > Virtual sensors > Additional sensors.
3. Uygulamada **Şimdi dene** ile alarmı hemen başlatıp mantığı test edebilirsin.

## Dosyalar
- `MainActivity.kt`: alarm saati, eşik kaydırıcısı, canlı lux, "şu anki ışığı eşik yap" kalibrasyonu
- `AlarmReceiver.kt`: zamanı gelince servisi başlatır
- `AlarmService.kt`: sesi çalar, titreştirir, ışık sensörünü dinler, 30 sn sayacını yönetir
- `AlarmActivity.kt`: alarm ekranı (ilerleme çubuğu, acil kapat)
- `Prefs.kt`: ayarlar, `HOLD_MS` sabiti (süreyi buradan değiştir)

## Ekran kapalıyken / arka planda çalışma
- Alarm `setAlarmClock` ile sisteme kurulur: uygulama kapalı, ekran kapalı, telefon Doze'da olsa da tetiklenir.
- Tetiklenince ön plan servisi başlar; CPU uyumasın diye wake lock tutar, ışık sensörünü dinler ve ekranı açar.
- `BootReceiver` telefon yeniden başlayınca veya uygulama güncellenince kayıtlı alarmı geri kurar.
- Ana ekrandaki "Arka planda çalışma durumu" kutusu şunları kontrol eder, "Eksik izinleri tamamla" sırayla ister:
  bildirim izni, kilit ekranında tam ekran açma izni (Android 14+), pil kısıtlaması yok.
- Xiaomi, Huawei, Oppo, Samsung gibi markalarda ayrıca "otomatik başlat" / "uygulamayı uyutma" ayarını
  elle açman gerekebilir ("Uygulama ayarlarını aç" düğmesi).
- Alarm kurduktan sonra uygulamayı son uygulamalardan **kaydırarak kapatmak** sorun olmaz, ama
  "Zorla durdur" yaparsan Android alarmı iptal eder.

## Prototipte olmayanlar
- Telefon kapalıyken alarm saati gelirse (kaçırılan alarm) bildirim gösterme
- Tekrarlayan alarm (her gün / hafta içi)
- Özel zil sesi seçimi
- Uygulama ikonu (varsayılan ikon kullanılır)

## Web uygulaması (PWA)
`docs/` klasörü GitHub Pages ile yayınlanır: https://anilatas.github.io/isik-alarmi/
Tarayıcıda açıp "Yükle" ile telefona uygulama olarak eklenir.
