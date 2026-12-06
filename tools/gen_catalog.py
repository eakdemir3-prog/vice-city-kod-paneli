"""Vice City Kod Paneli - çevrimdışı hile kataloğu üreticisi.

Kullanım: python3 tools/gen_catalog.py app/src/main/assets/catalog.json
Kapsam: GTA Vice City 10th Anniversary (Android, 2012) — PC klasik sürümüyle aynı
klavye kodları. Definitive Edition'a özel kodlar hariç tutulur.
"""
import json, sys, os

SOURCES = {
    "vandal-pc": {"title": "Vandal — GTA Vice City PC Cheats (Klasik + Definitive ayrımı)",
                  "url": "https://vandal.elespanol.com/en/grand-theft-auto-vice-city/grand-theft-auto-vice-city-pc-cheats.html"},
    "gamefaqs-android": {"title": "GameFAQs — Vice City 10th Anniversary Edition (Android) Cheats",
                         "url": "https://gamefaqs.gamespot.com/android/688109-grand-theft-auto-vice-city-10th-anniversary-edition/cheats"},
    "cheatsguru-android": {"title": "CheatsGuru — Vice City 10th Anniversary Edition (Android)",
                           "url": "https://www.cheatsguru.com/android/grand_theft_auto_vice_city_10th_anniversary_edition/cheats/2197270.htm"},
    "chaptercheats-android": {"title": "ChapterCheats — Keyboard Cheat mode (Android 10th Anniversary)",
                              "url": "https://www.chaptercheats.com/cheat/android/112507/grand-theft-auto-vice-city-10th-anniversary-edition/code/17856"},
    "esports-android": {"title": "esports.net — GTA Vice City Cheat Codes for Android",
                        "url": "https://www.esports.net/wiki/guides/gta-vice-city-cheat-codes-android"},
    "sportskeeda-android": {"title": "Sportskeeda — GTA Vice City mobile cheats (Android)",
                            "url": "https://sportskeeda.com/gta/gta-vice-city-cheat-codes-android"},
    "upcomer-mobile": {"title": "Upcomer — GTA Vice City cheats for mobile",
                       "url": "https://upcomer.com/all-gta-vice-city-mobile-cheats-codes"},
    "gtazone-mobile": {"title": "GTA-Zone — GTA Vice City Cheat Codes (mobil notları)",
                       "url": "https://gta-zone.com/news/gta-vice-city-cheat-codes/"},
    "gamuters-android": {"title": "Gamuters — GTA Vice City Cheats (Android bölümü)",
                         "url": "https://gamuters.com/gaming/gta/gta-vice-city-cheats-for-pc-playstation-android-and-xbox/"},
}

# Mobil/Android listelerinde adı geçen kodlar (karşılaştırma için)
LISTS = {
    "sportskeeda-android": "ASPIRINE THUGSTOOLS PROFESSIONALTOOLS NUTTERTOOLS PANZER SEAWAYS BIGBANG GETTHEREFAST GRIPISEVERYTHING LEAVEMEALONE CHASESTAT ALOVELYDAY APLEASANTDAY",
    "upcomer-mobile": "ASPIRINE PRECIOUSPROTECTION LEAVEMEALONE YOUWONTTAKEMEALIVE THUGSTOOLS PROFESSIONALTOOLS NUTTERTOOLS PANZER SEAWAYS BIGBANG GETTHEREAMAZINGLYFAST GETTHEREFAST GRIPISEVERYTHING CHASESTAT ALOVELYDAY APLEASANTDAY ICANTTAKEITANYMORE COMEFLYWITHME",
    "esports-android": "ASPIRINE PRECIOUSPROTECTION ICANTTAKEITANYMORE THUGSTOOLS PROFESSIONALTOOLS NUTTERTOOLS BIGBANG SEAWAYS GRIPISEVERYTHING COMEFLYWITHME LEAVEMEALONE YOUWONTTAKEMEALIVE FIGHTFIGHTFIGHT NOBODYLIKESME OURGODGIVENRIGHTTOBEARARMS CHICKSWITHGUNS FANNYMAGNET TRAVELINSTYLE GETTHEREQUICKLY BETTERTHANWALKING GETTHEREVERYFASTINDEED GETTHEREAMAZINGLYFAST ROCKANDROLLCAR PANZER THELASTRIDE GETTHEREFAST RUBBISHCAR ALOVELYDAY CATSANDDOGS CANTSEEATHING APLEASANTDAY IWANTITPAINTEDBLACK AHAIRDRESSERSCAR GREENLIGHT WHEELSAREALLINEED LOADSOFLITTLETHINGS",
    "gamefaqs-android": "FIGHTFIGHTFIGHT FANNYMAGNET LIFEISPASSINGMEBY MIAMITRAFFIC GREENLIGHT IWANTITPAINTEDBLACK WHEELSAREALLINEED AHAIRDRESSERSCAR",
    "chaptercheats-android": "GREENLIGHT PRECIOUSPROTECTION GRIPISEVERYTHING CHICKSWITHGUNS IWANTITPAINTEDBLACK TRAVELINSTYLE GETTHEREQUICKLY BETTERTHANWALKING SEAWAYS LOADSOFLITTLETHINGS BIGBANG WELOVEOURDICK COMEFLYWITHME LIFEISPASSINGMEBY ONSPEED",
    "cheatsguru-android": "RUBBISHCAR ROCKANDROLLCAR LIFEISPASSINGMEBY LOADSOFLITTLETHINGS CATSANDDOGS ALOVELYDAY",
    "gtazone-mobile": "PANZER LEAVEMEALONE",
    "gamuters-android": "COMEFLYWITHME CANTSEEATHING PRECIOUSPROTECTION ASPIRINE GRIPISEVERYTHING ILOOKLIKEHILARY NOBODYLIKESME",
}
LISTS = {k: set(v.split()) for k, v in LISTS.items()}

CATEGORIES = [
    {"id": "can_zirh", "name": "Can ve Zırh"},
    {"id": "silahlar", "name": "Silahlar"},
    {"id": "polis", "name": "Polis"},
    {"id": "arac_cagirma", "name": "Araç Çağırma"},
    {"id": "surus_trafik", "name": "Sürüş ve Trafik"},
    {"id": "hava", "name": "Hava"},
    {"id": "saat_hiz", "name": "Saat ve Oyun Hızı"},
    {"id": "yayalar", "name": "Yayalar"},
    {"id": "gorunum", "name": "Karakter Görünümü"},
]

CLASSIC_NOTE = ("Klasik PC sürümüne ait kod; mobil hile listelerinin çoğunda geçmiyor. "
                "Android'deki etkisi kaynaklarda ayrıca doğrulanmamış.")

# (kod, kategori, Türkçe ad, açıklama, alternatif yazımlar, sürüm notu)
C = [
    ("ASPIRINE", "can_zirh", "Canı doldur", "Canı tamamen doldurur; araçtaysan aracı da onarır.", [], None),
    ("PRECIOUSPROTECTION", "can_zirh", "Tam zırh", "Zırhı tamamen doldurur.", [], None),
    ("ICANTTAKEITANYMORE", "can_zirh", "Karakteri öldür", "Tommy anında ölür; hastaneden yeniden başlarsın.",
     ["CANTTAKEITANYMORE"],
     "Bazı mobil rehberler kodu baştaki I olmadan (CANTTAKEITANYMORE) yazıyor. PC listelerindeki tam yazım gönderilir."),

    ("THUGSTOOLS", "silahlar", "Hafif silah seti", "1. silah setini verir: yakın dövüş silahı, tabanca ve temel silahlar.", [], None),
    ("PROFESSIONALTOOLS", "silahlar", "Orta silah seti", "2. silah setini verir: daha güçlü tabanca, tüfek ve otomatik silahlar.", [], None),
    ("NUTTERTOOLS", "silahlar", "Ağır silah seti", "3. silah setini verir: roketatar, minigun gibi ağır silahlar.", [], None),

    ("LEAVEMEALONE", "polis", "Aranma seviyesini düşür", "Polis aranma yıldızlarını siler.", [],
     "Mobil sürümde yalnızca iki yıldız sildiği bildiriliyor; PC listeleri tamamen sıfırladığını yazıyor."),
    ("YOUWONTTAKEMEALIVE", "polis", "Aranma seviyesini artır", "Aranma seviyesini iki yıldız yükseltir.", [],
     "PC listeleri +2 yıldız diyor; bazı mobil rehberler en yüksek seviyeye çıkardığını yazıyor."),
    ("CHASESTAT", "polis", "Medya ilgisini göster", "Aranırken (2+ yıldız) ekranda medya ilgisi göstergesini açar.", [], None),

    ("PANZER", "arac_cagirma", "Rhino tankı çağır", "Yanına bir Rhino tankı getirir.", [],
     "Mobil sürümde ilk kullanımda tank yerine Landstalker, sonra rastgele araç verdiği bildiriliyor."),
    ("TRAVELINSTYLE", "arac_cagirma", "Bloodring Banger (A) çağır", "Bloodring Banger yarış arabasının 1. varyantını getirir.", [], None),
    ("GETTHEREQUICKLY", "arac_cagirma", "Bloodring Banger (B) çağır", "Bloodring Banger yarış arabasının 2. varyantını getirir.", [],
     "Bir Android rehberi bu kodu yalnızca \"Racer\" diye anlatıyor; PC listeleri Bloodring Banger B diyor."),
    ("BETTERTHANWALKING", "arac_cagirma", "Caddy çağır", "Golf arabası (Caddy) getirir.", [], None),
    ("GETTHEREVERYFASTINDEED", "arac_cagirma", "Hotring Racer (A) çağır", "Hotring Racer yarış arabasının 1. varyantını getirir.", [], None),
    ("GETTHEREAMAZINGLYFAST", "arac_cagirma", "Hotring Racer (B) çağır", "Hotring Racer yarış arabasının 2. varyantını getirir.", [], None),
    ("THELASTRIDE", "arac_cagirma", "Cenaze arabası çağır", "Romero's Hearse cenaze arabasını getirir.", [], None),
    ("GETTHEREFAST", "arac_cagirma", "Sabre Turbo çağır", "Sabre Turbo kas arabasını getirir.", [], None),
    ("RUBBISHCAR", "arac_cagirma", "Çöp kamyonu çağır", "Trashmaster çöp kamyonunu getirir.", [], None),
    ("ROCKANDROLLCAR", "arac_cagirma", "Love Fist limuzini çağır", "Love Fist grubunun limuzinini getirir.", [], None),

    ("BIGBANG", "surus_trafik", "Araçları patlat", "Yakındaki tüm araçları patlatır.", [], None),
    ("GRIPISEVERYTHING", "surus_trafik", "Kusursuz yol tutuşu", "Araçların yol tutuşunu ve yönetimini iyileştirir.", [], None),
    ("SEAWAYS", "surus_trafik", "Arabalar suda gitsin", "Arabalar suyun üstünde gidebilir.", [], None),
    ("COMEFLYWITHME", "surus_trafik", "Arabalar uçsun", "Arabalar hızlanınca havalanıp uçabilir.", [], None),
    ("AIRSHIP", "surus_trafik", "Tekneler uçsun", "Tekneler hızlanınca havalanıp uçabilir.", [], None),
    ("LOADSOFLITTLETHINGS", "surus_trafik", "Büyük tekerlekler", "Spor arabaların tekerleklerini büyütür, bazı araçları değiştirir.", [], None),
    ("MIAMITRAFFIC", "surus_trafik", "Agresif trafik", "Yeni trafik daha hızlı ve saldırgan sürer.", [], None),
    ("IWANTITPAINTEDBLACK", "surus_trafik", "Siyah trafik", "Yeni çıkan trafik araçları siyah olur.", [], None),
    ("AHAIRDRESSERSCAR", "surus_trafik", "Pembe trafik", "Yeni çıkan trafik araçları pembe olur.", [], None),
    ("GREENLIGHT", "surus_trafik", "Işıklar hep yeşil", "Trafik ışıkları sürekli yeşil yanar.", [], None),
    ("WHEELSAREALLINEED", "surus_trafik", "Görünmez araçlar", "Araç gövdeleri kaybolur, yalnızca tekerlekler görünür.", [], CLASSIC_NOTE.replace(
        "mobil hile listelerinin çoğunda geçmiyor", "bazı Android listelerinde geçiyor, bazılarında geçmiyor")),

    ("FANNYMAGNET", "yayalar", "Kadınlar seni takip etsin", "Bazı kadın yayalar Tommy'nin peşinden gelir.", [], None),
    ("CHICKSWITHGUNS", "yayalar", "Silahlı kadın çete", "Vercetti çetesinin yerine silahlı kadınlar gelir.", [], None),
    ("OURGODGIVENRIGHTTOBEARARMS", "yayalar", "Silahlı yayalar", "Yeni çıkan yayalar silah taşır.", [], None),
    ("NOBODYLIKESME", "yayalar", "Yayalar saldırsın", "Yayalar Tommy'ye saldırır. Kayıt yüklenene kadar geri alınamaz.", [], None),
    ("FIGHTFIGHTFIGHT", "yayalar", "Yaya isyanı", "Yayalar birbirine saldırır. Kayıt yüklenene kadar geri alınamaz.", [], None),
    ("HOPINGIRL", "yayalar", "Yaya arabana binsin", "Yakındaki bir yaya arabana yolcu olarak biner.", [], CLASSIC_NOTE),

    ("STILLLIKEDRESSINGUP", "gorunum", "Rastgele kılık", "Tommy rastgele bir yaya görünümüne geçer.", [], None),
    ("IWANTBIGTITS", "gorunum", "Candy Suxxx görünümü", "Candy Suxxx olarak oynarsın.", [], None),
    ("ILOOKLIKEHILARY", "gorunum", "Hilary King görünümü", "Hilary King olarak oynarsın.", [], None),
    ("LOOKLIKELANCE", "gorunum", "Lance Vance görünümü", "Lance Vance olarak oynarsın.", [], None),
    ("WELOVEOURDICK", "gorunum", "Dick (Love Fist) görünümü", "Love Fist grubundan Dick olarak oynarsın.", [], None),
    ("MYSONISALAWYER", "gorunum", "Ken Rosenberg görünümü", "Ken Rosenberg olarak oynarsın.", [], None),
    ("ROCKANDROLLMAN", "gorunum", "Jezz Torrent görünümü", "Love Fist solisti Jezz Torrent olarak oynarsın.", [], None),
    ("FOXYLITTLETHING", "gorunum", "Mercedes Cortez görünümü", "Mercedes Cortez olarak oynarsın.", [], None),
    ("ONEARMEDBANDIT", "gorunum", "Phil Cassidy görünümü", "Phil Cassidy olarak oynarsın.", [], None),
    ("CHEATSHAVEBEENCRACKED", "gorunum", "Ricardo Diaz görünümü", "Ricardo Diaz olarak oynarsın.", [], None),
    ("IDONTHAVETHEMONEYSONNY", "gorunum", "Sonny Forelli görünümü", "Sonny Forelli olarak oynarsın.", [], None),
    ("DEEPFRIEDMARSBARS", "gorunum", "Kilolu Tommy", "Tommy'nin kolları ve bacakları kalınlaşır.", [], CLASSIC_NOTE),
    ("PROGRAMMER", "gorunum", "Zayıf Tommy", "Tommy'nin kolları ve bacakları incelir.", [], CLASSIC_NOTE),
    ("CERTAINDEATH", "gorunum", "Sigara içen Tommy", "Tommy ağzında sigarayla görünür.", [], CLASSIC_NOTE),

    ("ALOVELYDAY", "hava", "Pırıl pırıl güneş", "Havayı çok güneşli yapar.", [], None),
    ("APLEASANTDAY", "hava", "Güzel hava", "Güneşli ya da hafif bulutlu hava.", [],
     "Kaynaklar etkiyi \"güzel hava\", \"hafif bulutlu\" ve \"kapalı\" olarak farklı anlatıyor."),
    ("ABITDRIEG", "hava", "Bulutlu hava", "Havayı bulutlu/kapalı yapar.", [], None),
    ("CANTSEEATHING", "hava", "Sisli hava", "Havayı sisli yapar.", [], None),
    ("CATSANDDOGS", "hava", "Yağmur ve fırtına", "Yağmurlu, fırtınalı hava getirir.", [], None),

    ("LIFEISPASSINGMEBY", "saat_hiz", "Saat hızlansın", "Oyun içi saat daha hızlı ilerler.", [], None),
    ("ONSPEED", "saat_hiz", "Oyunu hızlandır", "Oyunun genel hızını artırır.", [], None),
    ("BOOOOOORING", "saat_hiz", "Oyunu yavaşlat", "Oyunun genel hızını düşürür (6 adet O).", [], None),
]

EXCLUDED = [
    {"code": "YOUCANTLEAVEMEALONE", "reason": "Definitive Edition'a özel (ölümsüzlük)."},
    {"code": "EXPANDDOME", "reason": "Definitive Edition'a özel (büyük kafa)."},
    {"code": "FLYINGWAYS", "reason": "Definitive Edition'a özel (Skimmer). Bir Android rehberi listeliyor ama DE kodu."},
    {"code": "AMERICAHELICOPTER", "reason": "Definitive Edition'a özel (Hunter). Bir Android rehberi listeliyor ama DE kodu."},
    {"code": "KANGAROO", "reason": "Vice City kodu olarak belgelenmemiş; yalnızca bir mobil rehberde geçiyor."},
    {"code": "NOTHINGENDS", "reason": "Vice City kod listelerinde yok; doğrulanamadı."},
    {"code": "GIVEUSPOWERTOREVENGE, WOWPOWER, JUSTALITTLEFASTER, WORLDISMAD, BANG, MEGASPEED",
     "reason": "Tek bir blog listesinde geçiyor, PC/Android kod listeleriyle örtüşmüyor; doğrulanamadı."},
]

def main(out):
    ids = set()
    cheats = []
    for code, cat, name, desc, aliases, note in C:
        assert code.isalpha() and code.isupper(), code
        assert code not in ids, code
        ids.add(code)
        assert cat in {c["id"] for c in CATEGORIES}
        srcs = ["vandal-pc"] + [k for k, s in LISTS.items() if code in s]
        if "gamefaqs-android" not in srcs:
            srcs.append("gamefaqs-android")  # "PC sürümüyle aynı kodlar" genel ifadesi
        if "cheatsguru-android" not in srcs:
            srcs.append("cheatsguru-android")  # "PC'deki tüm hileler oyunda var" genel ifadesi
        cheats.append({
            "id": code.lower(), "name": name, "code": code, "aliases": aliases,
            "description": desc, "category": cat, "sources": srcs,
            "testStatus": "TEST_BEKLIYOR", "versionNote": note,
        })
    for k, s in LISTS.items():
        unknown = s - ids
        assert not unknown, (k, unknown)
    data = {
        "game": "GTA Vice City 10th Anniversary (Android)",
        "targetPackage": "com.rockstargames.gtavc",
        "catalogVersion": 1,
        "categories": CATEGORIES,
        "sources": [{"id": k, **v} for k, v in SOURCES.items()],
        "cheats": cheats,
        "excluded": EXCLUDED,
    }
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
    print(f"{len(cheats)} hile yazıldı -> {out}")
    from collections import Counter
    print(Counter(c["category"] for c in cheats))

if __name__ == "__main__":
    main(sys.argv[1])
