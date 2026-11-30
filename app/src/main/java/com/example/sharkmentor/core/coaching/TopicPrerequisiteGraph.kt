package com.example.sharkmentor.core.coaching

import com.example.sharkmentor.data.local.entity.TopicGoalEntity
import java.util.Locale

/**
 * Node in the multi-hop, cross-subject YKS Prerequisite Directed Acyclic Graph (DAG).
 *
 * - [difficultyTier]: 1 = Temel Zemin, 2 = Orta-Temel, 3 = Orta, 4 = İleri, 5 = Zirve/Sentez
 * - [prerequisites]: Ordered list of prerequisite node IDs (may cross subjects, e.g.
 *   Fizik Atışlar -> Mat Trigonometri, Kimya pH/Asit-Baz Dengesi -> Mat Logaritma).
 */
data class TopicPrerequisiteNode(
    val id: String,
    val subjectFamily: String,
    val canonicalName: String,
    val keywords: List<String>,
    val difficultyTier: Int,
    val prerequisites: List<String> = emptyList()
)

data class ResolvedPrerequisiteChain(
    val targetNode: TopicPrerequisiteNode?,
    val orderedFoundationNodes: List<TopicPrerequisiteNode>,
    val blockingWeakPrereq: TopicPrerequisiteNode?,
    val blockingGoalLevel: Int?,
    val isCrossSubjectDependency: Boolean = false
)

/**
 * Mark 88 Multi-Layer Prerequisite DAG & Foundation-to-Advanced Curriculum Engine.
 *
 * Covers Matematik, Geometri, Fizik, Kimya, Biyoloji, Türkçe, Edebiyat, Tarih, and Coğrafya
 * with recursive multi-hop resolution AND cross-subject dependencies (e.g. Matematik -> Fizik/Kimya).
 * 100% Pure-JVM for deterministic unit testing and fast on-device execution.
 */
object TopicPrerequisiteGraph {

    private val TR_LOCALE = Locale("tr")

    val allNodes: List<TopicPrerequisiteNode> = listOf(
        // ── MATEMATİK (Temel -> İleri) ──────────────────────────────────────
        TopicPrerequisiteNode("mat_temel", "Matematik", "Temel Kavramlar", listOf("temel kavram", "sayı küme"), 1),
        TopicPrerequisiteNode("mat_basamak", "Matematik", "Sayı Basamakları", listOf("sayı basamak", "basamak"), 1, listOf("mat_temel")),
        TopicPrerequisiteNode("mat_bolme", "Matematik", "Bölme ve Bölünebilme", listOf("bölme", "bölünebilme"), 1, listOf("mat_temel")),
        TopicPrerequisiteNode("mat_ebob", "Matematik", "EBOB - EKOK", listOf("ebob", "ekok"), 2, listOf("mat_bolme")),
        TopicPrerequisiteNode("mat_rasyonel", "Matematik", "Rasyonel Sayılar", listOf("rasyonel"), 1, listOf("mat_temel")),
        TopicPrerequisiteNode("mat_denklem1", "Matematik", "Birinci Dereceden Denklemler", listOf("birinci dereceden denklem", "1. dereceden denklem"), 1, listOf("mat_temel", "mat_rasyonel")),
        TopicPrerequisiteNode("mat_esitsizlik1", "Matematik", "Basit Eşitsizlikler", listOf("basit eşitsizlik"), 2, listOf("mat_denklem1")),
        TopicPrerequisiteNode("mat_mutlak", "Matematik", "Mutlak Değer", listOf("mutlak değer", "mutlak deger"), 2, listOf("mat_esitsizlik1")),
        TopicPrerequisiteNode("mat_uslu", "Matematik", "Üslü Sayılar", listOf("üslü", "uslu"), 2, listOf("mat_temel", "mat_rasyonel")),
        TopicPrerequisiteNode("mat_koklu", "Matematik", "Köklü Sayılar", listOf("köklü", "koklu"), 2, listOf("mat_uslu")),
        TopicPrerequisiteNode("mat_carpan", "Matematik", "Çarpanlara Ayırma", listOf("çarpanlara ayırma", "carpanlara ayirma", "özdeşlik"), 2, listOf("mat_denklem1", "mat_uslu")),
        TopicPrerequisiteNode("mat_oran", "Matematik", "Oran - Orantı", listOf("oran", "orantı"), 2, listOf("mat_denklem1")),
        TopicPrerequisiteNode("mat_problem", "Matematik", "Problemler", listOf("problem"), 3, listOf("mat_denklem1", "mat_oran")),
        TopicPrerequisiteNode("mat_kume", "Matematik", "Kümeler ve Mantık", listOf("küme", "mantık"), 2, listOf("mat_temel")),
        TopicPrerequisiteNode("mat_fonksiyon", "Matematik", "Fonksiyonlar", listOf("fonksiyon"), 3, listOf("mat_denklem1", "mat_kume")),
        TopicPrerequisiteNode("mat_polinom", "Matematik", "Polinomlar", listOf("polinom"), 3, listOf("mat_fonksiyon", "mat_carpan")),
        TopicPrerequisiteNode("mat_denklem2", "Matematik", "İkinci Dereceden Denklemler", listOf("ikinci dereceden denklem", "2. dereceden denklem", "karmaşık sayı"), 3, listOf("mat_carpan", "mat_denklem1")),
        TopicPrerequisiteNode("mat_parabol", "Matematik", "Parabol", listOf("parabol"), 3, listOf("mat_fonksiyon", "mat_denklem2")),
        TopicPrerequisiteNode("mat_esitsizlik2", "Matematik", "İkinci Dereceden Eşitsizlikler", listOf("ikinci dereceden eşitsizlik", "eşitsizlik sistem"), 4, listOf("mat_fonksiyon", "mat_denklem2")),
        TopicPrerequisiteNode("mat_trigonometri", "Matematik", "Trigonometri", listOf("trigonometri"), 4, listOf("mat_fonksiyon", "geo_dik_ucgen")),
        TopicPrerequisiteNode("mat_logaritma", "Matematik", "Logaritma", listOf("logaritma"), 4, listOf("mat_uslu", "mat_fonksiyon")),
        TopicPrerequisiteNode("mat_dizi", "Matematik", "Diziler", listOf("dizi", "diziler"), 4, listOf("mat_fonksiyon")),
        TopicPrerequisiteNode("mat_pko", "Matematik", "Permütasyon, Kombinasyon ve Olasılık", listOf("permütasyon", "kombinasyon", "olasılık", "binom"), 4, listOf("mat_temel", "mat_kume")),
        TopicPrerequisiteNode("mat_limit", "Matematik", "Limit ve Süreklilik", listOf("limit", "süreklilik"), 4, listOf("mat_fonksiyon", "mat_carpan")),
        TopicPrerequisiteNode("mat_turev", "Matematik", "Türev", listOf("türev", "turev"), 5, listOf("mat_fonksiyon", "mat_limit")),
        TopicPrerequisiteNode("mat_integral", "Matematik", "İntegral", listOf("integral"), 5, listOf("mat_fonksiyon", "mat_limit", "mat_turev")),

        // ── GEOMETRİ ────────────────────────────────────────────────────────
        TopicPrerequisiteNode("geo_acilar", "Geometri", "Doğruda ve Üçgende Açılar", listOf("doğruda açı", "üçgende açı", "açılar"), 1),
        TopicPrerequisiteNode("geo_dik_ucgen", "Geometri", "Dik ve Özel Üçgenler", listOf("dik üçgen", "özel üçgen", "pisagor", "ikizkenar", "eşkenar"), 2, listOf("geo_acilar")),
        TopicPrerequisiteNode("geo_benzerlik", "Geometri", "Üçgende Eşlik ve Benzerlik", listOf("benzerlik", "eşlik"), 3, listOf("geo_acilar", "geo_dik_ucgen")),
        TopicPrerequisiteNode("geo_alan", "Geometri", "Üçgende Alan", listOf("üçgende alan"), 3, listOf("geo_dik_ucgen", "geo_benzerlik")),
        TopicPrerequisiteNode("geo_dortgen", "Geometri", "Çokgenler ve Dörtgenler", listOf("çokgen", "dörtgen", "yamuk", "paralelkenar", "eşkenar dörtgen", "dikdörtgen", "kare", "deltoid"), 3, listOf("geo_dik_ucgen", "geo_benzerlik", "geo_alan")),
        TopicPrerequisiteNode("geo_cember", "Geometri", "Çemberde Açı ve Uzunluk", listOf("çemberde açı", "çemberde uzunluk", "çember"), 4, listOf("geo_dik_ucgen", "geo_benzerlik")),
        TopicPrerequisiteNode("geo_daire", "Geometri", "Dairede Alan", listOf("dairede alan", "daire"), 4, listOf("geo_cember")),
        TopicPrerequisiteNode("geo_analitik", "Geometri", "Analitik Geometri", listOf("analitik geometri", "doğrunun analitiği", "noktanın analitiği"), 4, listOf("geo_dik_ucgen", "mat_fonksiyon")),
        TopicPrerequisiteNode("geo_kati", "Geometri", "Katı Cisimler", listOf("katı cisim", "prizma", "piramit", "silindir", "koni", "küre"), 5, listOf("geo_dortgen", "geo_daire")),
        TopicPrerequisiteNode("geo_cember_analitik", "Geometri", "Çemberin Analitiği", listOf("çemberin analitiği"), 5, listOf("geo_cember", "geo_analitik")),

        // ── FİZİK (with cross-subject Matematik/Geometri links!) ────────────
        TopicPrerequisiteNode("fiz_giris", "Fizik", "Fizik Bilimine Giriş", listOf("fizik bilimine giriş"), 1),
        TopicPrerequisiteNode("fiz_madde", "Fizik", "Madde ve Özellikleri", listOf("madde ve özellik"), 1, listOf("fiz_giris")),
        TopicPrerequisiteNode("fiz_vektor", "Fizik", "Vektörler", listOf("vektör", "vektor"), 2, listOf("geo_dik_ucgen")),
        TopicPrerequisiteNode("fiz_hareket", "Fizik", "Kuvvet ve Hareket", listOf("kuvvet ve hareket", "bağıl hareket", "doğrusal hareket"), 2, listOf("fiz_vektor")),
        TopicPrerequisiteNode("fiz_newton", "Fizik", "Newton'un Hareket Yasaları", listOf("newton"), 3, listOf("fiz_vektor", "fiz_hareket")),
        TopicPrerequisiteNode("fiz_atislar", "Fizik", "Atışlar", listOf("atış", "atislar", "sabit ivmeli"), 4, listOf("fiz_hareket", "fiz_newton", "mat_trigonometri")),
        TopicPrerequisiteNode("fiz_enerji", "Fizik", "İş, Güç ve Enerji", listOf("iş, güç", "iş güç", "enerji"), 3, listOf("fiz_newton")),
        TopicPrerequisiteNode("fiz_momentum", "Fizik", "İtme ve Çizgisel Momentum", listOf("itme", "momentum"), 4, listOf("fiz_newton", "fiz_enerji")),
        TopicPrerequisiteNode("fiz_tork", "Fizik", "Tork, Denge ve Kütle Merkezi", listOf("tork", "kütle merkezi", "ağırlık merkezi", "denge"), 4, listOf("fiz_vektor", "fiz_newton")),
        TopicPrerequisiteNode("fiz_basit_makine", "Fizik", "Basit Makineler", listOf("basit makine"), 3, listOf("fiz_tork", "fiz_enerji")),
        TopicPrerequisiteNode("fiz_cembersel", "Fizik", "Düzgün Çembersel Hareket", listOf("çembersel hareket", "açısal momentum", "kepler"), 4, listOf("fiz_newton", "fiz_enerji")),
        TopicPrerequisiteNode("fiz_harmonik", "Fizik", "Basit Harmonik Hareket", listOf("harmonik"), 5, listOf("fiz_cembersel", "mat_trigonometri")),
        TopicPrerequisiteNode("fiz_elektrostatik", "Fizik", "Elektrostatik ve Elektrik Akımı", listOf("elektrostatik", "elektrik akım", "elektrik devre"), 2, listOf("fiz_giris")),
        TopicPrerequisiteNode("fiz_elektrik_alan", "Fizik", "Elektrik Alan, Potansiyel ve Sığa", listOf("elektrik alan", "elektriksel potansiyel", "sığa", "kondansatör"), 4, listOf("fiz_elektrostatik", "fiz_vektor")),
        TopicPrerequisiteNode("fiz_manyetizma", "Fizik", "Manyetik Alan ve İndüksiyon", listOf("manyetik", "manyetizma", "indüksiyon"), 4, listOf("fiz_elektrik_alan")),
        TopicPrerequisiteNode("fiz_alternatif", "Fizik", "Alternatif Akım ve Transformatörler", listOf("alternatif akım", "transformatör"), 5, listOf("fiz_manyetizma")),
        TopicPrerequisiteNode("fiz_dalga", "Fizik", "Dalgalar", listOf("dalga", "dalgalar"), 3, listOf("fiz_hareket")),
        TopicPrerequisiteNode("fiz_optik", "Fizik", "Optik", listOf("optik", "ayna", "mercek", "kırılma"), 3, listOf("geo_acilar", "geo_benzerlik")),
        TopicPrerequisiteNode("fiz_modern", "Fizik", "Modern Fizik ve Atom Fiziği", listOf("modern fizik", "fotoelektrik", "compton", "atom fiziği", "radyoaktivite"), 5, listOf("fiz_dalga", "fiz_enerji")),

        // ── KİMYA (with cross-subject Matematik Logaritma link!) ────────────
        TopicPrerequisiteNode("kim_bilim", "Kimya", "Kimya Bilimi", listOf("kimya bilimi"), 1),
        TopicPrerequisiteNode("kim_atom", "Kimya", "Atom ve Periyodik Sistem", listOf("atom ve periyodik", "periyodik sistem", "atom yapısı"), 1, listOf("kim_bilim")),
        TopicPrerequisiteNode("kim_etkilesim", "Kimya", "Kimyasal Türler Arası Etkileşimler", listOf("kimyasal tür", "etkileşim", "bağlar"), 2, listOf("kim_atom")),
        TopicPrerequisiteNode("kim_haller", "Kimya", "Maddenin Halleri", listOf("maddenin halleri"), 2, listOf("kim_etkilesim")),
        TopicPrerequisiteNode("kim_mol", "Kimya", "Mol Kavramı ve Temel Kanunlar", listOf("mol", "temel kanun"), 2, listOf("kim_atom", "mat_oran")),
        TopicPrerequisiteNode("kim_hesaplama", "Kimya", "Kimyasal Tepkimeler ve Hesaplamalar", listOf("kimyasal hesaplama", "kimyasal tepkime"), 3, listOf("kim_mol")),
        TopicPrerequisiteNode("kim_karisim", "Kimya", "Karışımlar", listOf("karışım"), 2, listOf("kim_etkilesim")),
        TopicPrerequisiteNode("kim_asit_baz", "Kimya", "Asitler, Bazlar ve Tuzlar", listOf("asitler, bazlar", "asit baz tuz"), 2, listOf("kim_hesaplama")),
        TopicPrerequisiteNode("kim_modern_atom", "Kimya", "Modern Atom Teorisi", listOf("modern atom", "orbital", "kuantum sayı"), 3, listOf("kim_atom")),
        TopicPrerequisiteNode("kim_gaz", "Kimya", "Gazlar", listOf("gazlar"), 3, listOf("kim_haller", "kim_mol")),
        TopicPrerequisiteNode("kim_cozelti", "Kimya", "Sıvı Çözeltiler ve Çözünürlük", listOf("sıvı çözelti", "çözünürlük", "koligatif"), 3, listOf("kim_karisim", "kim_mol")),
        TopicPrerequisiteNode("kim_enerji", "Kimya", "Kimyasal Tepkimelerde Enerji", listOf("tepkimelerde enerji", "entalpi", "hess"), 3, listOf("kim_hesaplama")),
        TopicPrerequisiteNode("kim_hiz", "Kimya", "Kimyasal Tepkimelerde Hız", listOf("tepkimelerde hız", "tepkime hızı"), 4, listOf("kim_hesaplama", "kim_enerji")),
        TopicPrerequisiteNode("kim_denge", "Kimya", "Kimyasal Tepkimelerde Denge", listOf("tepkimelerde denge", "kimyasal denge"), 4, listOf("kim_hiz")),
        TopicPrerequisiteNode("kim_asit_denge", "Kimya", "Asit-Baz ve Çözünürlük Dengesi (pH / Kçç)", listOf("asit-baz denge", "asit baz denge", "kçç", "ph", "tampon", "titrasyon"), 5, listOf("kim_asit_baz", "kim_denge", "mat_logaritma")),
        TopicPrerequisiteNode("kim_elektro", "Kimya", "Kimya ve Elektrik (Elektrokimya)", listOf("elektrokimya", "kimya ve elektrik", "redoks", "pil", "elektroliz"), 5, listOf("kim_modern_atom", "kim_denge")),
        TopicPrerequisiteNode("kim_organik", "Kimya", "Organik Kimya", listOf("organik", "karbon kimya", "hidrokarbon", "alkol", "aldehit", "karboksilik"), 5, listOf("kim_modern_atom", "kim_etkilesim")),

        // ── BİYOLOJİ ────────────────────────────────────────────────────────
        TopicPrerequisiteNode("bio_temel", "Biyoloji", "Canlıların Ortak Özellikleri ve Temel Bileşenler", listOf("ortak özellik", "temel bileşen", "enzim", "karbonhidrat", "protein"), 1),
        TopicPrerequisiteNode("bio_hucre", "Biyoloji", "Hücre ve Organeller", listOf("hücre ve organel", "hücre"), 1, listOf("bio_temel")),
        TopicPrerequisiteNode("bio_gecis", "Biyoloji", "Hücre Zarından Madde Geçişleri", listOf("madde geçiş", "osmoz", "difüzyon"), 2, listOf("bio_hucre")),
        TopicPrerequisiteNode("bio_sinif", "Biyoloji", "Canlıların Sınıflandırılması", listOf("sınıflandırma"), 2, listOf("bio_hucre")),
        TopicPrerequisiteNode("bio_bolunme", "Biyoloji", "Hücre Bölünmeleri (Mitoz ve Mayoz)", listOf("hücre bölünme", "mitoz", "mayoz"), 2, listOf("bio_hucre")),
        TopicPrerequisiteNode("bio_ureme", "Biyoloji", "Eşeyli ve Eşeysiz Üreme", listOf("üreme"), 2, listOf("bio_bolunme")),
        TopicPrerequisiteNode("bio_kalitim", "Biyoloji", "Kalıtım ve Genetik", listOf("kalıtım", "genetik", "mendel", "soyağacı"), 3, listOf("bio_bolunme")),
        TopicPrerequisiteNode("bio_ekosistem", "Biyoloji", "Ekosistem ve Popülasyon Ekolojisi", listOf("ekosistem", "ekoloji", "komünite", "popülasyon"), 2, listOf("bio_temel")),
        TopicPrerequisiteNode("bio_sinir", "Biyoloji", "Sinir Sistemi ve Endokrin Sistem", listOf("sinir sistemi", "endokrin", "hormon"), 3, listOf("bio_hucre", "bio_gecis")),
        TopicPrerequisiteNode("bio_duyu", "Biyoloji", "Duyu Organları ve Destek-Hareket", listOf("duyu organ", "destek ve hareket", "kas", "iskelet"), 3, listOf("bio_sinir")),
        TopicPrerequisiteNode("bio_sindirim", "Biyoloji", "Sindirim ve Dolaşım Sistemi", listOf("sindirim", "dolaşım", "bağışıklık"), 3, listOf("bio_temel", "bio_gecis")),
        TopicPrerequisiteNode("bio_solunum_sis", "Biyoloji", "Solunum ve Üriner Sistem", listOf("üriner", "boşaltım", "solunum sistemi"), 3, listOf("bio_sindirim")),
        TopicPrerequisiteNode("bio_genden_proteine", "Biyoloji", "Genden Proteine (Nükleik Asitler & Protein Sentezi)", listOf("genden proteine", "protein sentezi", "dna", "rna", "replikasyon", "transkripsiyon"), 4, listOf("bio_temel", "bio_hucre", "bio_kalitim")),
        TopicPrerequisiteNode("bio_enerji", "Biyoloji", "Canlılarda Enerji Dönüşümleri (Fotosentez & Solunum)", listOf("fotosentez", "hücresel solunum", "enerji dönüşüm", "kemosentez", "atp"), 4, listOf("bio_temel", "bio_hucre")),
        TopicPrerequisiteNode("bio_bitki", "Biyoloji", "Bitki Biyolojisi", listOf("bitki biyolojisi", "bitkilerde"), 5, listOf("bio_hucre", "bio_enerji")),

        // ── TÜRKÇE ──────────────────────────────────────────────────────────
        TopicPrerequisiteNode("tr_sozcuk", "Türkçe", "Sözcükte Anlam", listOf("sözcükte anlam"), 1),
        TopicPrerequisiteNode("tr_cumle", "Türkçe", "Cümlede Anlam", listOf("cümlede anlam"), 1, listOf("tr_sozcuk")),
        TopicPrerequisiteNode("tr_paragraf", "Türkçe", "Paragrafta Anlam ve Yapı", listOf("paragraf"), 2, listOf("tr_cumle")),
        TopicPrerequisiteNode("tr_ses", "Türkçe", "Ses Bilgisi", listOf("ses bilgisi"), 1),
        TopicPrerequisiteNode("tr_yapi", "Türkçe", "Sözcükte Yapı ve Ekler", listOf("sözcükte yapı", "ekler"), 2, listOf("tr_ses")),
        TopicPrerequisiteNode("tr_yazim", "Türkçe", "Yazım Kuralları ve Noktalama", listOf("yazım kuralları", "noktalama"), 2, listOf("tr_ses", "tr_yapi")),
        TopicPrerequisiteNode("tr_turler", "Türkçe", "Sözcük Türleri (İsim, Sıfat, Zamir, Zarf)", listOf("sözcük tür", "isim", "sıfat", "zamir", "zarf", "edat", "bağlaç"), 2, listOf("tr_yapi")),
        TopicPrerequisiteNode("tr_fiil", "Türkçe", "Fiiller, Fiilimsiler ve Ek Fiil", listOf("fiiller", "fiilimsi", "ek fiil", "eylem"), 3, listOf("tr_yapi", "tr_turler")),
        TopicPrerequisiteNode("tr_ogeler", "Türkçe", "Cümlenin Ögeleri", listOf("cümlenin ögeleri", "cümle ögeleri"), 3, listOf("tr_turler", "tr_fiil")),
        TopicPrerequisiteNode("tr_cati", "Türkçe", "Fiilde Çatı ve Cümle Türleri", listOf("fiilde çatı", "cümle türleri"), 4, listOf("tr_fiil", "tr_ogeler")),
        TopicPrerequisiteNode("tr_bozukluk", "Türkçe", "Anlatım Bozuklukları", listOf("anlatım bozukluğu", "anlatım bozukluk"), 4, listOf("tr_ogeler", "tr_cati")),

        // ── EDEBİYAT ────────────────────────────────────────────────────────
        TopicPrerequisiteNode("edb_siir", "Edebiyat", "Şiir Bilgisi ve Söz Sanatları", listOf("şiir bilgisi", "edebi sanat", "söz sanat"), 1),
        TopicPrerequisiteNode("edb_islamiyet_oncesi", "Edebiyat", "İslamiyet Öncesi ve Geçiş Dönemi", listOf("islamiyet öncesi", "geçiş dönemi"), 2, listOf("edb_siir")),
        TopicPrerequisiteNode("edb_halk", "Edebiyat", "Halk Edebiyatı", listOf("halk edebiyatı"), 2, listOf("edb_siir")),
        TopicPrerequisiteNode("edb_divan", "Edebiyat", "Divan Edebiyatı", listOf("divan edebiyatı"), 3, listOf("edb_siir")),
        TopicPrerequisiteNode("edb_tanzimat", "Edebiyat", "Tanzimat Edebiyatı", listOf("tanzimat"), 3, listOf("edb_divan")),
        TopicPrerequisiteNode("edb_servet", "Edebiyat", "Servetifünun ve Fecriati", listOf("servetifünun", "servet-i fünun", "fecriati"), 3, listOf("edb_tanzimat")),
        TopicPrerequisiteNode("edb_milli", "Edebiyat", "Milli Edebiyat", listOf("milli edebiyat"), 4, listOf("edb_servet")),
        TopicPrerequisiteNode("edb_cumhuriyet", "Edebiyat", "Cumhuriyet Dönemi Türk Edebiyatı", listOf("cumhuriyet dönemi"), 5, listOf("edb_milli")),

        // ── TARİH ───────────────────────────────────────────────────────────
        TopicPrerequisiteNode("tar_bilim", "Tarih", "Tarih Bilimi ve İlk Çağ Uygarlıkları", listOf("tarih bilimi", "ilk çağ", "insanlığın ilk"), 1),
        TopicPrerequisiteNode("tar_turk", "Tarih", "İslamiyet Öncesi ve Türk-İslam Tarihi", listOf("islamiyet öncesi türk", "ilk türk", "türk-islam", "türk islam", "selçuklu"), 2, listOf("tar_bilim")),
        TopicPrerequisiteNode("tar_osmanli_kurulus", "Tarih", "Osmanlı Kuruluş, Yükselme ve Kültür-Medeniyet", listOf("osmanlı kuruluş", "osmanlı yükselme", "beylikten devlete", "kültür ve medeniyet"), 2, listOf("tar_turk")),
        TopicPrerequisiteNode("tar_osmanli_degisim", "Tarih", "Osmanlı Duraklama, Gerileme ve Dağılma", listOf("duraklama", "gerileme", "dağılma", "ıslahat", "denge siyaseti"), 3, listOf("tar_osmanli_kurulus")),
        TopicPrerequisiteNode("tar_kurtulus", "Tarih", "20. Yüzyıl Başları ve Kurtuluş Savaşı", listOf("20. yüzyıl", "mondros", "kurtuluş savaşı", "milli mücadele", "tbmm"), 4, listOf("tar_osmanli_degisim")),
        TopicPrerequisiteNode("tar_inkilap", "Tarih", "Atatürk İlke ve İnkılapları", listOf("atatürk ilke", "inkılap"), 4, listOf("tar_kurtulus")),
        TopicPrerequisiteNode("tar_cagdas", "Tarih", "Çağdaş Türk ve Dünya Tarihi", listOf("çağdaş türk", "soğuk savaş", "ikinci dünya"), 5, listOf("tar_inkilap")),

        // ── COĞRAFYA ────────────────────────────────────────────────────────
        TopicPrerequisiteNode("cog_konum", "Coğrafya", "Doğa, İnsan ve Coğrafi Konum", listOf("doğa ve insan", "coğrafi konum", "dünya'nın şekli", "hareketleri"), 1),
        TopicPrerequisiteNode("cog_harita", "Coğrafya", "Harita Bilgisi", listOf("harita"), 2, listOf("cog_konum")),
        TopicPrerequisiteNode("cog_iklim", "Coğrafya", "İklim Bilgisi ve Büyük İklim Tipleri", listOf("iklim", "atmosfer", "basınç", "rüzgar", "nem"), 2, listOf("cog_konum")),
        TopicPrerequisiteNode("cog_kuvvet", "Coğrafya", "İç ve Dış Kuvvetler", listOf("iç kuvvet", "dış kuvvet", "yer şekil"), 3, listOf("cog_harita")),
        TopicPrerequisiteNode("cog_nufus", "Coğrafya", "Nüfus ve Yerleşme", listOf("nüfus", "yerleşme", "göç"), 3, listOf("cog_iklim")),
        TopicPrerequisiteNode("cog_turkiye", "Coğrafya", "Türkiye'nin Yer Şekilleri, İklimi ve Ekonomisi", listOf("türkiye'nin", "türkiye iklim", "türkiye ekonomi"), 4, listOf("cog_iklim", "cog_kuvvet")),
        TopicPrerequisiteNode("cog_bolge", "Coğrafya", "Bölgeler, Ulaşım ve Küresel Ortam", listOf("bölgeler", "ulaşım", "küresel", "çevre ve toplum"), 4, listOf("cog_nufus", "cog_turkiye"))
    )

    private val nodeById: Map<String, TopicPrerequisiteNode> = allNodes.associateBy { it.id }

    fun normalizeSubjectFamily(subject: String): String {
        val lower = subject.lowercase(TR_LOCALE)
        return when {
            lower.contains("geo") -> "Geometri"
            lower.contains("mat") -> "Matematik"
            lower.contains("fiz") -> "Fizik"
            lower.contains("kim") -> "Kimya"
            lower.contains("biy") || lower.contains("bio") -> "Biyoloji"
            lower.contains("edeb") -> "Edebiyat"
            lower.contains("türk") || lower.contains("turk") || lower.contains("paragraf") -> "Türkçe"
            lower.contains("tar") -> "Tarih"
            lower.contains("coğ") || lower.contains("cog") -> "Coğrafya"
            else -> subject.trim()
        }
    }

    /**
     * Finds the best matching DAG node for `(subject, topicName)`.
     */
    fun findNode(subject: String, topicName: String): TopicPrerequisiteNode? {
        val clean = topicName.lowercase(TR_LOCALE)
            .replace(Regex("""^\d+[\.\)\-\s]+([Gg]ün[\s:\-]*)?"""), "")
            .trim()
        if (clean.isBlank()) return null

        val family = normalizeSubjectFamily(subject)
        val sameFamily = allNodes.filter { it.subjectFamily.equals(family, ignoreCase = true) }
        val pool = if (sameFamily.isNotEmpty()) sameFamily + allNodes.filter { it !in sameFamily } else allNodes

        // Exact canonical match first
        pool.firstOrNull { node ->
            val canon = node.canonicalName.lowercase(TR_LOCALE)
            clean == canon || clean == canon.substringBefore(" (").trim()
        }?.let { return it }

        // Longest keyword match wins (so "asit-baz denge" beats "asit", "ikinci dereceden eşitsizlik" beats "eşitsizlik")
        var bestNode: TopicPrerequisiteNode? = null
        var bestScore = 0
        for (node in pool) {
            val sameFamBonus = if (node.subjectFamily.equals(family, ignoreCase = true)) 100 else 0
            for (kw in node.keywords) {
                if (clean.contains(kw)) {
                    val score = sameFamBonus + kw.length
                    if (score > bestScore) {
                        bestScore = score
                        bestNode = node
                    }
                }
            }
        }
        return bestNode
    }

    /**
     * Returns ALL transitive prerequisite ancestors of [nodeId] in strict foundation-first
     * topological order (excluding [nodeId] itself). Cycle-safe.
     */
    fun getTopologicalAncestors(nodeId: String): List<TopicPrerequisiteNode> {
        val ordered = mutableListOf<TopicPrerequisiteNode>()
        val visiting = HashSet<String>()
        val visited = HashSet<String>()

        fun dfs(currentId: String) {
            if (currentId in visited || currentId in visiting) return
            visiting.add(currentId)
            val node = nodeById[currentId] ?: return
            for (prereqId in node.prerequisites) {
                dfs(prereqId)
            }
            visiting.remove(currentId)
            visited.add(currentId)
            if (currentId != nodeId) {
                ordered.add(node)
            }
        }

        dfs(nodeId)
        return ordered
    }

    /**
     * Resolves the complete prerequisite chain for `(subject, requestedTopic)` against [studentTopicGoals].
     *
     * - Checks ALL transitive ancestors in foundation-first topological order (e.g., for `İntegral`,
     *   checks `Temel Kavramlar -> Denklemler -> Fonksiyonlar -> Limit -> Türev`).
     * - Also checks cross-subject prerequisites (e.g., `Fizik Atışlar` -> `Matematik Trigonometri`;
     *   `Kimya pH / Asit-Baz Dengesi` -> `Matematik Logaritma`).
     * - When [detectUnrecordedDirectPrereqs] is `true` and the student has no mastery record for a
     *   critical direct prerequisite (e.g. asks for `İntegral` while `Limit` / `Türev` aren't recorded
     *   at level >= 3), surfaces the earliest unmastered foundation cleanly.
     */
    fun resolvePrerequisiteChain(
        subject: String,
        requestedTopic: String,
        studentTopicGoals: List<TopicGoalEntity>,
        detectUnrecordedDirectPrereqs: Boolean = false
    ): ResolvedPrerequisiteChain {
        val targetNode = findNode(subject, requestedTopic)
            ?: return ResolvedPrerequisiteChain(null, emptyList(), null, null, false)

        val ancestors = getTopologicalAncestors(targetNode.id)
        if (ancestors.isEmpty()) {
            return ResolvedPrerequisiteChain(targetNode, emptyList(), null, null, false)
        }

        val activeGoals = studentTopicGoals.filter { !it.isDeleted }
        val targetFamily = targetNode.subjectFamily

        fun findMatchingGoal(node: TopicPrerequisiteNode): TopicGoalEntity? {
            val canonCore = node.canonicalName.lowercase(TR_LOCALE).substringBefore(" (").trim()
            return activeGoals.firstOrNull { goal ->
                val gFam = normalizeSubjectFamily(goal.subject)
                val famCompatible = gFam.equals(node.subjectFamily, ignoreCase = true) ||
                    (gFam == "Matematik" && node.subjectFamily == "Geometri")
                if (!famCompatible) return@firstOrNull false
                val gTopic = goal.topic.lowercase(TR_LOCALE)
                gTopic.contains(canonCore) ||
                    canonCore.contains(gTopic) ||
                    node.keywords.any { kw -> kw.length >= 4 && gTopic.contains(kw) }
            }
        }

        // 1. Prioritize direct & multi-hop prerequisites that ARE recorded in studentTopicGoals with weak mastery (0..2).
        // Walk ancestors in foundation-first order; prefer direct prerequisites or earliest weak foundation.
        val weakDirectOrAncestor = ancestors.firstOrNull { anc ->
            val goal = findMatchingGoal(anc)
            goal != null && goal.currentLevel in 0..2
        }
        if (weakDirectOrAncestor != null) {
            val matchedGoal = findMatchingGoal(weakDirectOrAncestor)
            return ResolvedPrerequisiteChain(
                targetNode = targetNode,
                orderedFoundationNodes = ancestors,
                blockingWeakPrereq = weakDirectOrAncestor,
                blockingGoalLevel = matchedGoal?.currentLevel,
                isCrossSubjectDependency = !weakDirectOrAncestor.subjectFamily.equals(targetFamily, ignoreCase = true)
            )
        }

        // 2. Optional strict check: if target is advanced (tier >= 4) and a direct prerequisite is completely
        // unrecorded in studentTopicGoals (i.e. student has never mastered it at level >= 3), flag the earliest direct prereq.
        if (detectUnrecordedDirectPrereqs && targetNode.difficultyTier >= 4) {
            val directPrereqNodes = targetNode.prerequisites.mapNotNull { nodeById[it] }
            val unrecordedDirect = directPrereqNodes.firstOrNull { direct ->
                findMatchingGoal(direct) == null
            }
            if (unrecordedDirect != null) {
                return ResolvedPrerequisiteChain(
                    targetNode = targetNode,
                    orderedFoundationNodes = ancestors,
                    blockingWeakPrereq = unrecordedDirect,
                    blockingGoalLevel = null,
                    isCrossSubjectDependency = !unrecordedDirect.subjectFamily.equals(targetFamily, ignoreCase = true)
                )
            }
        }

        return ResolvedPrerequisiteChain(
            targetNode = targetNode,
            orderedFoundationNodes = ancestors,
            blockingWeakPrereq = null,
            blockingGoalLevel = null,
            isCrossSubjectDependency = false
        )
    }

    /**
     * Computes a deterministic pedagogical sort rank `(difficultyTier * 100 + topologicalDepth * 10 + catalogIndex)`
     * so foundation topics ALWAYS precede advanced topics across every subject.
     */
    fun pedagogicalSortRank(subject: String, topicName: String): Int {
        val node = findNode(subject, topicName)
        if (node != null) {
            val depth = getTopologicalAncestors(node.id).size
            val idx = allNodes.indexOf(node).coerceAtLeast(0)
            return node.difficultyTier * 1000 + depth * 50 + idx
        }
        return 10_000 + BookCampManager.canonicalTopicIndex(subject, topicName)
    }

    /**
     * Sorts a list of topic names from foundational -> advanced using the multi-hop prerequisite DAG.
     */
    fun sortTopicsFoundationToAdvanced(subject: String, topics: List<String>): List<String> {
        if (topics.size <= 1) return topics
        return topics.withIndex()
            .sortedWith(
                compareBy<IndexedValue<String>> { pedagogicalSortRank(subject, it.value) }
                    .thenBy { it.index }
            )
            .map { it.value }
    }

    /**
     * Builds a compact, high-signal prerequisite & difficulty roadmap injected into AI Coach
     * weekly planner prompts so the LLM respects exact foundation -> advanced & cross-subject chains.
     */
    fun buildCompactPrerequisitePrompt(studentTopicGoals: List<TopicGoalEntity>): String {
        val active = studentTopicGoals.filter { !it.isDeleted }
        val weak = active.filter { it.currentLevel in 0..2 }
        val lines = mutableListOf<String>()

        lines.add("[KONU ÖNKOŞUL GRAFİ & TEMELDEN ZORA ZİNCİRİ (ZORUNLU PEDAGOJİK KURAL)]:")
        lines.add("- Her derste Temel (Seviye 1-2) -> Orta (Seviye 3) -> İleri (Seviye 4-5) sırasını kesin koru.")
        lines.add("- Çapraz Ders Bağımlılıkları: Fizik Atışlar/Harmonik için Mat Trigonometri; Kimya pH/Asit-Baz Dengesi için Mat Logaritma; Fizik Vektörler/Optik için Geometri Üçgenler ön koşuldur.")

        val detectedChains = LinkedHashSet<String>()
        for (goal in weak.take(18)) {
            val resolved = resolvePrerequisiteChain(
                subject = goal.subject,
                requestedTopic = goal.topic,
                studentTopicGoals = active,
                detectUnrecordedDirectPrereqs = false
            )
            val node = resolved.targetNode ?: continue
            val directPrereqs = node.prerequisites.mapNotNull { nodeById[it] }
            if (directPrereqs.isNotEmpty()) {
                val prereqLabels = directPrereqs.joinToString(" + ") { p ->
                    if (!p.subjectFamily.equals(node.subjectFamily, ignoreCase = true)) {
                        "${p.subjectFamily}:${p.canonicalName}"
                    } else {
                        p.canonicalName
                    }
                }
                detectedChains.add("  • ${goal.subject} • ${node.canonicalName} (Zorluk ${node.difficultyTier}/5, Hakimiyet ${goal.currentLevel}/5) <- Ön Koşul: [$prereqLabels]")
            }
        }
        if (detectedChains.isNotEmpty()) {
            lines.add("- Öğrencinin zayıf konularında tespit edilen aktif ön koşul zincirleri:")
            lines.addAll(detectedChains.take(12))
        }
        return lines.joinToString("\n")
    }
}
