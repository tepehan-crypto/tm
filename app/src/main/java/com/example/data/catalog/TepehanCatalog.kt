package com.example.data.catalog

import com.example.R
import com.example.data.model.HeritageCategory
import com.example.data.model.HeritagePlace
import com.example.data.model.NewsArticle

object TepehanCatalog {

    val heritagePlaces: List<HeritagePlace> = listOf(
        HeritagePlace(
            id = "tepehan_tas_camii",
            name = "Tepehan Tarihi Taş Camii ve Çeşmesi",
            subtitle = "Merkez Mahallesi • Kesme Taş Mimari",
            era = "19. Yüzyıl Sonu - Osmanlı Dönemi",
            category = HeritageCategory.HISTORICAL,
            description = "Tepehan meydanının kalbinde yer alan tarihi cami ve hemen bitişiğindeki kemerli taş çeşme, bölgenin geleneksel kesme kireçtaşı işçiliğinin en zarif örneklerindendir. Avlusundaki taş kemerlerde bitkisel ve geometrik motifler görülür.",
            culturalHighlights = listOf(
                "El işçiliği kesme taş kemer",
                "Tarihi avlu çeşmesi",
                "Cuma ve bayram buluşma noktası"
            ),
            latitude = 38.1872,
            longitude = 38.7654,
            mapX = 0.48f,
            mapY = 0.50f,
            imageRes = R.drawable.img_tepehan_heritage
        ),
        HeritagePlace(
            id = "siro_cayi_vadisi",
            name = "Şiro Çayı Vadisi ve Tarihi Taş Köprü",
            subtitle = "Vadi Tabanı • Doğa ve Tarih Rotası",
            era = "Antik ve Orta Çağ Kervan Yolu",
            category = HeritageCategory.HISTORICAL,
            description = "Fırat havzasına uzanan Şiro Çayı boyunca yükselen sarp kanyonlar, tarih boyunca kervan geçişlerine ev sahipliği yapmıştır. Vadi tabanındaki eski taş köprü kalıntıları ve bahar aylarında çağlayan su sesi yürüyüşçülerin gözdesidir.",
            culturalHighlights = listOf(
                "Tarihi kervan geçiş izleri",
                "Bahar yürüyüş parkuru",
                "Kanyon seyir noktaları"
            ),
            latitude = 38.2035,
            longitude = 38.7980,
            mapX = 0.68f,
            mapY = 0.61f,
            imageRes = R.drawable.img_tepehan_valley
        ),
        HeritagePlace(
            id = "kubbe_dagi_gecidi",
            name = "Kubbe Dağı Yaylası ve Seyir Tepesi",
            subtitle = "2.200m Rakım • Serin Yayla Havası",
            era = "Yüzyıllık Yaylacılık Geleneği",
            category = HeritageCategory.NATURE,
            description = "Tepehan'ın kuzeybatısında yükselen Kubbe Dağı geçidi, yaz aylarında serin yaylaları, kekik kokulu meraları ve panoramik vadi manzarasıyla bilinir. Bölge halkı için yayla göçü ve şenlik geleneğinin yaşatıldığı yerdir.",
            culturalHighlights = listOf(
                "Panoramik Fırat ve vadi manzarası",
                "Endemik dağ florası ve kekik meraları",
                "Yaz yayla buluşmaları"
            ),
            latitude = 38.2480,
            longitude = 38.6850,
            mapX = 0.24f,
            mapY = 0.24f,
            imageRes = R.drawable.img_tepehan_valley
        ),
        HeritagePlace(
            id = "nemrut_dogu_yolu",
            name = "Nemrut Dağı Doğu Kültür Rotası",
            subtitle = "Tepehan - Nemrut Geçiş Hattı",
            era = "M.Ö. 1. Yüzyıl • Kommagene Krallığı",
            category = HeritageCategory.LANDMARK,
            description = "Tepehan, UNESCO Dünya Mirası Nemrut Dağı'nın kuzeydoğu yaklaşım rotası üzerinde stratejik bir konuma sahiptir. Güneşin doğuşunu ve batışını izlemek için gelen gezginler Tepehan üzerinden tarihi dağ yolunu kullanır.",
            culturalHighlights = listOf(
                "UNESCO Dünya Mirası bağlantı yolu",
                "Kommagene tarihi izleri",
                "Gün doğumu fotoğraf rotası"
            ),
            latitude = 38.0410,
            longitude = 38.7410,
            mapX = 0.36f,
            mapY = 0.84f,
            imageRes = R.drawable.img_tepehan_heritage
        ),
        HeritagePlace(
            id = "tepehan_kayisi_kultur",
            name = "Geleneksel Kayısı Kurutma ve Pestil Kültürü",
            subtitle = "Tepehan Bağları ve Teras Bahçeleri",
            era = "Yaşayan Somut Olmayan Miras",
            category = HeritageCategory.CULTURAL,
            description = "Yüksek rakımın ve güneşin verdiği eşsiz aromayla yetişen Tepehan kayısıları, yaz sonunda sergilerde kurutulur; pekmez, pestil, cevizli sucuk ve gün kurusu hazırlanarak imece kültürüyle kışa saklanır.",
            culturalHighlights = listOf(
                "İmece usulü hasat ve sergileme",
                "Gün kurusu ve doğal pestil yapımı",
                "Yöresel misafir ikram geleneği"
            ),
            latitude = 38.1815,
            longitude = 38.7740,
            mapX = 0.56f,
            mapY = 0.37f,
            imageRes = R.drawable.img_tepehan_culture
        ),
        HeritagePlace(
            id = "tas_evler_el_sanatlari",
            name = "Teraslı Taş Evler ve El Dokuma Kilimler",
            subtitle = "Yukarı Mahalle • Geleneksel Konutlar",
            era = "19. - 20. Yüzyıl Başları",
            category = HeritageCategory.CULTURAL,
            description = "Yamaca kademeli olarak oturtulmuş iki katlı taş evler, kışın sıcak yazın serin tutan kalın duvarlarıyla dikkat çeker. Evlerin içindeki kök boyalı kilim motifleri ve bakır mutfak eşyaları Tepehan kültürünü yansıtır.",
            culturalHighlights = listOf(
                "Yamaç mimarisi ve taş işçiliği",
                "Kök boyalı yöresel kilim desenleri",
                "Bakır semaver ve çay sohbetleri"
            ),
            latitude = 38.1910,
            longitude = 38.7590,
            mapX = 0.30f,
            mapY = 0.46f,
            imageRes = R.drawable.img_tepehan_culture
        ),
        HeritagePlace(
            id = "ulucinar_mesire",
            name = "Uluçınar Pınarı ve Şenlik Alanı",
            subtitle = "Doğu Yamacı • Topluluk Buluşma Yeri",
            era = "Geleneksel Buluşma Noktası",
            category = HeritageCategory.NATURE,
            description = "Asırlık çınar ağaçlarının gölgesindeki soğuk kaynak suyuyla bilinen mesire alanı, bahar ve yaz aylarında ailelerin, gurbetten dönen hemşehrilerin ve gençlerin bir araya geldiği doğal toplanma alanıdır.",
            culturalHighlights = listOf(
                "Soğuk dağ pınarı",
                "Asırlık çınar gölgeliği",
                "Hemşehri piknik ve etkinlik alanı"
            ),
            latitude = 38.1945,
            longitude = 38.8110,
            mapX = 0.80f,
            mapY = 0.35f,
            imageRes = R.drawable.img_tepehan_valley
        )
    )

    val newsArticles: List<NewsArticle> = listOf(
        NewsArticle(
            id = "news_1",
            title = "Tepehan Tarihi Taş Camii Avlusu ve Çeşmesi Yenileme Çalışması Tamamlandı",
            summary = "Yüzyıllık kesme taş dokusu korunarak yapılan çevre düzenlemesiyle meydan hem ibadete hem kültür gezilerine hazır hale getirildi.",
            fullBody = "Tepehan Merkez Mahallesi'nde yer alan ve bölgenin en önemli mimari miraslarından biri olan Tarihi Taş Camii ile kemerli taş çeşmesinde yürütülen temizlik ve çevre düzenleme çalışmaları tamamlandı.\n\nTaş ustalarının özgün kireç harcı ve geleneksel yontma teknikleriyle gerçekleştirdiği onarımda, avludaki oturma alanları ve ziyaretçi bilgilendirme levhaları yenilendi. Hafta sonları çevre ilçelerden gelen tarih meraklılarının ilk durağı haline gelen alan, fotoğraf tutkunlarını bekliyor.",
            category = "Kültür & Tarih",
            publishedDate = "Bugün • 09:30",
            sourceLabel = "TEPEHAN medya Kültür Masası",
            locationLabel = "Tepehan Merkez",
            imageRes = R.drawable.img_tepehan_heritage
        ),
        NewsArticle(
            id = "news_2",
            title = "Şiro Çayı Vadisi Doğa ve Kültür Yürüyüş Rotası İşaretlendi",
            summary = "12 kilometrelik vadi parkurunda seyir terasları, tarihi köprü noktaları ve yönlendirme tabelaları yerleştirildi.",
            fullBody = "Tepehanlı doğaseverler ve gönüllü rehberlerin katkısıyla Şiro Çayı Vadisi boyunca uzanan 12 kilometrelik kültür ve doğa yürüyüş rotası yenilendi.\n\nParkur üzerinde tarihi taş köprü kalıntısı, kuş gözlem noktası ve kayısı bahçeleri panoraması gibi 6 durak işaretlendi. Grup yürüyüşleri için etkinlikler sekmesinden hafta sonu buluşmalarına katılabilirsiniz.",
            category = "Gündem",
            publishedDate = "Dün • 16:45",
            sourceLabel = "TEPEHAN medya Haber",
            locationLabel = "Şiro Çayı Vadisi",
            imageRes = R.drawable.img_tepehan_valley
        ),
        NewsArticle(
            id = "news_3",
            title = "Geleneksel Tepehan Kayısı ve El Sanatları Buluşması Hazırlıkları Başladı",
            summary = "Yöresel gün kurusu kayısı, el dokuma kilim ve bakır işçiliği stantlarının kurulacağı şenlik programı duyuruldu.",
            fullBody = "Her yıl gurbetteki hemşehrilerle Tepehan sakinlerini bir araya getiren Kültür ve Hasat Buluşması için hazırlıklar hızlandı.\n\nProgram kapsamında fotoğraf sergisi, yöresel yemek tadımları, halk oyunları ve gençlik spor müsabakaları yer alacak. Etkinlikler bölümünden katılım durumunuzu bildirebilir, gruplarda organizasyon ekibiyle iletişim kurabilirsiniz.",
            category = "Etkinlik",
            publishedDate = "2 gün önce",
            sourceLabel = "TEPEHAN medya Topluluk",
            locationLabel = "Uluçınar Şenlik Alanı",
            imageRes = R.drawable.img_tepehan_culture
        ),
        NewsArticle(
            id = "news_4",
            title = "Kubbe Dağı Seyir Noktası Fotoğrafçılar İçin Yeni Güneş Doğumu Durağı Oldu",
            summary = "2.200 metre rakımlı yayla geçidi, bulut denizi ve Fırat vadisi manzarasıyla ziyaretçilerin ilgi odağı.",
            fullBody = "Son günlerde açık hava koşullarıyla birlikte Kubbe Dağı geçidinde oluşan bulut denizi manzarası fotoğraf sanatçılarının ilgisini çekiyor.\n\nTEPEHAN medya fotoğraf kulübü üyeleri hafta sonu sabah erken saatlerde çekim gezisi düzenleyecek. Çektiğiniz kareleri akışta 'Fotoğraf' etiketiyle paylaşarak topluluk albümüne katkıda bulunabilirsiniz.",
            category = "Yaşam",
            publishedDate = "3 gün önce",
            sourceLabel = "TEPEHAN medya Muhabiri",
            locationLabel = "Kubbe Dağı Geçidi",
            imageRes = R.drawable.img_tepehan_valley
        )
    )
}
