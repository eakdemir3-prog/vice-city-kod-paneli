# Vice City Kod Paneli

GTA Vice City **10th Anniversary** (Android, `com.rockstargames.gtavc`) için hile kodu paneli.
Kotlin + Jetpack Compose + `InputMethodService` (özel klavye). İnternet izni yok, katalog tamamen çevrimdışı.

> **Durum:** Kaynak kod tam. Bu teslimde derleme yapılamadı: çalışma ortamının Google Maven ve Maven
> Central erişimi kapalı olduğu için Android Gradle Plugin indirilemedi. Gerçek cihaz erişimi de yoktu.
> Bu yüzden ilk derleme `.github/workflows/android.yml` ile GitHub Actions'ta ya da Android Studio'da
> yapılmalı. Bütün kodlar **Test bekliyor** durumunda.

---

## Özellikler

**Oyun içi panel (özel klavye)**
- Klavye açılınca alttan **"Hangi hileyi çalıştırmak istiyorsun?"** paneli çıkar. Yatay ekrana göre boyutlanır, tam ekran metin kutusu kapalıdır.
- Üstte arama kutusu (panelin kendi A–Z arama klavyesiyle) ve kategori filtreleri. Varsayılan sekme **Tümü**. Ayrıca ★ Favoriler filtresi.
- Her satırda Türkçe ad, kısa açıklama, kod, test durumu ve gerekiyorsa "Sürüm notu" etiketi.
- Satıra dokununca seçim vurgulanır, **Hileyi Çalıştır** etkinleşir.
- Düğme yalnızca seçili kodu, aktif `InputConnection` üzerinden harf harf tuş olayı (KEY_DOWN/KEY_UP) olarak gönderir. Bağlantı gönderim sırasında değişirse durur; başka uygulamaya harf yazmaz.
- Gönderim bitince panel kapanır ve **"Kod gönderildi"** mesajı çıkar. Uygulama oyundaki etkiyi göremediği için hiçbir zaman "Hile aktif" demez.
- **İptal** paneli kapatır. Giriş bağlantısı yoksa kırmızı uyarı gösterilir ve düğme kapalı kalır.
- Başlıkta hedef uygulama görünür ("Hedef: Vice City" / başka paket / "Bağlantı yok").
- ⇄ düğmesi normal klavyeye geri döner.

**Paneli oyunda açma**
- Oyun klavye istemediği için panel iki yolla açılır:
  1. Oyunun üstünde duran, sürüklenebilir **VC düğmesi** (odak almaz, oyun odakta kalır).
  2. Kalıcı bildirimdeki **Paneli Aç** eylemi (yedek yol; perde kapandıktan ~1,2 sn sonra açar).

**Ana uygulama (dikey)**
- İlk açılışta adım adım kurulum: klavyeyi etkinleştir → seç → oyun üstü izin → bildirim izni → düğmeyi başlat.
- Tam katalog, arama (Türkçe karakter duyarsız), kategori filtreleri, Favoriler, Son Kullanılanlar.
- Her hilede **Kodu Kopyala**, alternatif yazımlar, sürüm notu, kaynak bağlantıları.
- "Oyun klavyeyi açmıyor mu?" kartı → Bluetooth/USB klavyeyle elle giriş adımları.
- Koyu lacivert zemin, neon turkuaz/pembe vurgular, 44–56 dp dokunma alanları, elle çizilmiş özgün ikonlar.

---

## Hile kataloğu

Dosya: `app/src/main/assets/catalog.json` — üretici: `tools/gen_catalog.py`

- **58 kod**, 9 kategori: Can ve Zırh (3), Silahlar (3), Polis (3), Araç Çağırma (10), Sürüş ve Trafik (11), Hava (5), Saat ve Oyun Hızı (3), Yayalar (6), Karakter Görünümü (14).
- Her kayıtta: `name` (Türkçe), `code`, `aliases` (alternatif yazımlar, tek kayıtta), `description`, `category`, `sources`, `testStatus`, `versionNote`.
- Farklı kodla çağrılan araç varyantları ayrı kayıt: Bloodring Banger A/B (`TRAVELINSTYLE` / `GETTHEREQUICKLY`), Hotring Racer A/B (`GETTHEREVERYFASTINDEED` / `GETTHEREAMAZINGLYFAST`).
- Android 10th Anniversary sürümü PC'deki **klasik** Vice City kodlarını kullanır (GameFAQs ve CheatsGuru Android sayfaları). Android'e özel listeler (Sportskeeda, Upcomer, esports.net, ChapterCheats, Gamuters) bu tam listeyle karşılaştırıldı; her kaydın `sources` alanı kodu hangi listelerin andığını gösterir.
- **Sürüm notu olanlar:** `ICANTTAKEITANYMORE` (mobil rehberlerde `CANTTAKEITANYMORE` yazımı), `LEAVEMEALONE` ve `YOUWONTTAKEMEALIVE` (etki farklı anlatılıyor), `GETTHEREQUICKLY`, `APLEASANTDAY`, ve klasik sürüme özgü olup mobil listelerin çoğunda geçmeyen `WHEELSAREALLINEED`, `HOPINGIRL`, `DEEPFRIEDMARSBARS`, `PROGRAMMER`, `CERTAINDEATH`.
- **Hariç tutulanlar:** Definitive Edition'a özel `YOUCANTLEAVEMEALONE`, `EXPANDDOME`, `FLYINGWAYS`, `AMERICAHELICOPTER`; Vice City kodu olarak doğrulanamayan `KANGAROO`, `NOTHINGENDS` ve tek bir blogda geçen uydurma görünümlü kodlar. Liste uygulamada ⓘ → "Katalog hakkında" altında da görünür.
- Bütün kayıtlar `TEST_BEKLIYOR`. Cihazda denedikçe `tools/gen_catalog.py` içindeki durumu `DOGRULANDI` veya `CALISMIYOR` yap ve JSON'u yeniden üret:
  ```
  python3 tools/gen_catalog.py app/src/main/assets/catalog.json
  ```

---

## Derleme

### A) GitHub Actions (bilgisayar gerekmez)
1. GitHub'da boş bir repo aç (ör. `vice-city-kod-paneli`) ve bu klasörün içeriğini yükle.
2. Her push'ta **Actions → Android APK** çalışır: katalog doğrulanır, `assembleDebug` ve lint çalışır.
3. Bittiğinde çalışmanın sayfasındaki **ViceCityKodPaneli-debug-apk** dosyasını indir, telefona kur.

### B) Android Studio
1. Klasörü **File → Open** ile aç (Android Studio Ladybug 2024.2+ / JDK 17).
2. Gradle eşitlemesi bitince **Run ▶** ya da `./gradlew assembleDebug`.
3. APK: `app/build/outputs/apk/debug/app-debug.apk`

Sürümler: AGP 8.7.3, Kotlin 2.0.21, Gradle 8.11.1, Compose BOM 2024.12.01, `minSdk 28`, `targetSdk 35`.

---

## Kurulum ve kullanım

1. APK'yı kur, **Vice City Kod Paneli**'ni aç.
2. **Klavyeyi etkinleştir** → ayarlarda "VC Kod Paneli (Klavye)" anahtarını aç. (Android'in standart "klavye yazdıklarını toplayabilir" uyarısı çıkar; uygulamanın internet izni yoktur.)
3. **Klavyeyi seç** → seçiciden "VC Kod Paneli".
4. **Oyun üstü düğmeye izin ver** ve (Android 13+) **bildirim izni** ver.
5. **Düğmeyi başlat**.
6. Vice City'yi aç, kayıtlı oyuna gir, **VC** düğmesine dokun → panel açılır → hileyi seç → **Hileyi Çalıştır**.
7. Panel kapanır, "Kod gönderildi" yazar. Oyun doğru kodda ekranda hile mesajı gösterir; etkiyi oradan kontrol et.
8. Oyundan çıkınca paneldeki ⇄ ile normal klavyene dön.

**Panel açılmazsa:** bildirimdeki "Paneli Aç"ı dene. O da olmazsa ana ekrandaki "Elle Giriş Adımları": Bluetooth ya da USB-OTG klavyeyi bağla, oyunda kodu harf harf yaz (Enter yok). Oyunda metin kutusu olmadığı için kopyalanan kod yapıştırılamaz.

**Gönderim (otomatik):** "Hileyi Çalıştır" → `CheatKeyboardService.runSelected()` → `deliver()` → `KeySender.sendCode()` → her harf için `KeySender.emit()` ile BAS, 120 ms bekle, BIRAK, 160 ms ara. Tuşlar `currentInputConnection`'a gider (oyunda metin kutusu olmadığı için Android'in oyun penceresine verdiği yedek bağlantı). Panel gönderim boyunca açık kalır, bittikten sonra kapanır. Bağlantı kaybolur ya da hedef değişirse (onStartInput/onFinishInput/onBind/onUnbind sayacı) gönderim durur, panelde hata görünür ve "Kod gönderildi" gösterilmez.

**Harf Klavyesi:** Panel başlığındaki "⌨ Harf Klavyesi" düğmesi. Aynı `KeySender.emit()` kullanılır; parmak basılı kaldıkça tuş basılı kalır. Elle tam bir kod yazıldığında ölçülen zamanlama kaydedilir; Harf Klavyesi oyunda çalışıp otomatik çalışmazsa otomatik gönderim bu zamanlamaya geçer.

**İki ayrı sonuç:** "Kod gönderildi" yalnızca Android'in bütün tuş olaylarını kabul ettiğini söyler. Oyunun hileyi işleyip işlemediği, panel tekrar açıldığında sorulur ("Can 100'e çıktı mı? Evet / Hayır"). "Oyunda test edildi" etiketi yalnızca "Evet" ile verilir.

**Giriş Testi** (ana ekranda pembe ⌨): oyunla aynı gönderme işlevi; ekranda yazı alanı yok, tuşlar pencere düzeyinde yakalanır. Sonuç tam olarak ASPIRINE ise başarılı. Giriş Testi başarılı olup oyun iki yönteme de tepki vermezse "Bu cihazda oyun içi giriş doğrulanamadı" gösterilir. Ekranda hata ayıklama günlüğü (hedef paket, bağlantı durumu, her olayın dönüş değeri) ve "Kopyala" düğmesi vardır; aynı satırlar Logcat'e `VCKodPaneli` etiketiyle yazılır.


---

## Cihaz testi (yapılmadı — teslimde cihaz erişimi yoktu)

Teknik test için üç kod, her biri **üç ayrı adımda** doğrulanmalı:

| Kod | 1. Panel oyunda açıldı mı? | 2. "Kod gönderildi" çıktı mı? | 3. Oyunda etki oldu mu? |
|---|---|---|---|
| `ASPIRINE` | ☐ | ☐ | ☐ Can barı doldu (araçtaysan araç onarıldı) |
| `PRECIOUSPROTECTION` | ☐ | ☐ | ☐ Zırh barı doldu |
| `GREENLIGHT` | ☐ | ☐ | ☐ Trafik ışıkları yeşil kaldı |

Not: 2. adım yalnızca tuş olaylarının bağlantıya verildiğini kanıtlar; 3. adım olmadan hile çalıştı sayılmaz.
Üçü de geçerse panel mekanizması doğrulanmış olur; diğer 55 kod tek tek denendikçe durumları güncellenir.

---

## Proje yapısı

```
app/src/main/
  AndroidManifest.xml            Activity (dikey), IME servisi, oyun üstü düğme servisi
  assets/catalog.json            58 kodluk çevrimdışı katalog
  res/xml/method.xml             Klavye tanımı
  java/com/eavisionlabs/vckodpaneli/
    data/Catalog.kt              Model, JSON okuma, Türkçe duyarsız arama
    data/UserPrefs.kt            Favoriler, son kullanılanlar, ayarlar
    ime/CheatKeyboardService.kt  InputMethodService + Compose paneli barındırma
    ime/KeySender.kt             Kodu tuş olaylarına çevirip gönderme
    ime/ImeBridge.kt             Düğme/bildirim → klavye servisi köprüsü
    overlay/FloatingButtonService.kt  VC düğmesi + bildirim eylemi
    ui/panel/CheatPanel.kt       Oyun içi yatay panel
    ui/main/                     Kurulum, katalog, elle giriş ekranları
    ui/theme/                    Renkler ve özgün ikonlar
tools/gen_catalog.py             Katalog üretici ve kaynak karşılaştırması
.github/workflows/android.yml    Bulutta APK derleme
```

## Teknik notlar

- Vice City'de metin kutusu yok; kodları tuş vuruşu olarak okuyor. Bu yüzden `commitText` değil, `sendKeyEvent` kullanılıyor. Odakta metin düzenleyici olmayan pencerelerde Android, klavyeye tuş olaylarını pencereye ileten bir yedek bağlantı verir; panel bu bağlantıyı kullanır.
- Panel `requestShowSelf` ile açılır; bunun için VC Kod Paneli **seçili klavye** olmalı ve oyun penceresi odakta olmalı. Bu davranış cihaz/Android sürümüne göre değişebilir ve gerçek cihazda doğrulanmadı.
- `onEvaluateFullscreenMode()` = `false`: yatayda tam ekran metin alanı açılmaz.

Kaynaklar `catalog.json` içindeki `sources` dizisinde bağlantılarıyla listelidir.
