package com.example.data.templates

import com.example.core.docengine.DocParagraph
import com.example.core.docengine.DocxContent
import com.example.core.docengine.ParagraphAlignment
import com.example.core.docengine.PptxContent
import com.example.core.docengine.SlideItem
import com.example.core.docengine.SlideLayout
import com.example.core.docengine.SlidePalette
import com.example.core.docengine.SpreadsheetData
import com.example.core.model.DocFormat

enum class TemplateCategory(val labelAz: String) {
    ALL("Hamısı"),
    APPLICATIONS("Ərizələr"),
    LEGAL("Etibarnamə & Akt"),
    CONTRACTS("Müqavilə"),
    FINANCE("Maliyyə"),
    CAREER("CV & Təqdimat"),
}

data class DocTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: TemplateCategory,
    val format: DocFormat,
    val isPro: Boolean = false,
    val placeholders: List<String> = emptyList(),
    val docxBuilder: ((Map<String, String>) -> DocxContent)? = null,
    val sheetBuilder: ((Map<String, String>) -> SpreadsheetData)? = null,
    val pptxBuilder: ((Map<String, String>) -> PptxContent)? = null,
)

object AzerbaijaniTemplates {

    val all: List<DocTemplate> = listOf(
        // ==================== ƏRİZƏLƏR (7) ====================
        DocTemplate(
            id = "az_ise_qebul",
            title = "İşə qəbul ərizəsi",
            subtitle = "Standart rəsmi iş müraciəti blankı",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət və rəhbər", "Ad, soyad, ata adı", "Vəzifə", "Telefon", "Tarix"),
            docxBuilder = { f ->
                val company = f["Şirkət və rəhbər"].orEmpty().ifBlank { "________________ MMC-nin direktoruna" }
                val person = f["Ad, soyad, ata adı"].orEmpty().ifBlank { "________________________________" }
                val role = f["Vəzifə"].orEmpty().ifBlank { "________________" }
                val phone = f["Telefon"].orEmpty().ifBlank { "+994 __ ___ __ __" }
                val date = f["Tarix"].orEmpty().ifBlank { "26.12.2026" }
                DocxContent(
                    listOf(
                        DocParagraph(text = company, isBold = true, alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = "$person tərəfindən", alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = "Əlaqə: $phone", alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = ""),
                        DocParagraph(text = "ƏRİZƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Xahiş edirəm, məni rəhbərlik etdiyiniz müəssisəyə \"$role\" vəzifəsinə işə qəbul edəsiniz. Müvafiq təhsilə və peşəkar təcrübəyə malikəm."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Ərizəyə əlavə edilir:", isBold = true),
                        DocParagraph(text = "Şəxsiyyət vəsiqəsinin surəti", isBullet = true),
                        DocParagraph(text = "CV / tərcümeyi-hal", isBullet = true),
                        DocParagraph(text = "Təhsil haqqında sənədin surəti", isBullet = true),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: $date", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_mezuniyyet",
            title = "Məzuniyyət ərizəsi",
            subtitle = "Əmək qanunvericiliyinə uyğun növbəti məzuniyyət",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət və rəhbər", "Ad, soyad, ata adı", "Vəzifə", "Başlama tarixi", "Gün sayı"),
            docxBuilder = { f ->
                val company = f["Şirkət və rəhbər"].orEmpty().ifBlank { "________________ MMC-nin direktoruna" }
                val person = f["Ad, soyad, ata adı"].orEmpty().ifBlank { "________________________________" }
                val role = f["Vəzifə"].orEmpty().ifBlank { "________________" }
                val start = f["Başlama tarixi"].orEmpty().ifBlank { "__.__.2026" }
                val days = f["Gün sayı"].orEmpty().ifBlank { "14" }
                DocxContent(
                    listOf(
                        DocParagraph(text = company, isBold = true, alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = "$role — $person tərəfindən", alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = ""),
                        DocParagraph(text = "ƏRİZƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Xahiş edirəm, mənə $start tarixindən etibarən $days təqvim günü müddətinə növbəti əmək məzuniyyəti verəsiniz."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: 26.12.2026", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_odenissiz_mezuniyyet",
            title = "Ödənişsiz məzuniyyət ərizəsi",
            subtitle = "Şəxsi və ya ailə səbəblərinə görə icazə",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Rəhbər", "Ad və soyad", "Tarix aralığı", "Səbəb"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = f["Rəhbər"].orEmpty().ifBlank { "________________ MMC-nin direktoruna" }, isBold = true, alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = f["Ad və soyad"].orEmpty().ifBlank { "________________" } + " tərəfindən", alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = ""),
                        DocParagraph(text = "ƏRİZƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Ailə vəziyyətimlə (${f["Səbəb"].orEmpty().ifBlank { "şəxsi səbəblə" }}) əlaqədar ${f["Tarix aralığı"].orEmpty().ifBlank { "__.__.2026 - __.__.2026" }} tarixlərində mənə ödənişsiz məzuniyyət verməyinizi xahiş edirəm."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: 26.12.2026", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_isden_cixma",
            title = "İşdən azad olunma ərizəsi",
            subtitle = "Öz xahişi ilə əmək müqaviləsinə xitam",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət və rəhbər", "Ad, soyad, ata adı", "Son iş tarixi"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = f["Şirkət və rəhbər"].orEmpty().ifBlank { "________________ MMC-nin direktoruna" }, isBold = true, alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = f["Ad, soyad, ata adı"].orEmpty().ifBlank { "________________" } + " tərəfindən", alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = ""),
                        DocParagraph(text = "ƏRİZƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Öz xahişimlə ${f["Son iş tarixi"].orEmpty().ifBlank { "__.__.2026" }} tarixindən etibarən tutduğum vəzifədən azad edilməyimi və əmək müqaviləmə xitam verilməyini xahiş edirəm."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: 26.12.2026", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_ezamiyyet",
            title = "Ezamiyyət ərizəsi",
            subtitle = "Xidməti səfər üçün təsdiq və avans müraciəti",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Ad və soyad", "Gediləcək şəhər", "Müddət", "Məqsəd"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "EZAMİYYƏT ƏRİZƏSİ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Əməkdaş: ${f["Ad və soyad"].orEmpty().ifBlank { "________________" }}", isBold = true),
                        DocParagraph(text = "Xahiş edirəm, \"${f["Məqsəd"].orEmpty().ifBlank { "müştəri görüşləri" }}\" məqsədilə ${f["Gediləcək şəhər"].orEmpty().ifBlank { "Gəncə" }} şəhərinə ${f["Müddət"].orEmpty().ifBlank { "3 gün" }} müddətinə ezamiyyətə göndərilməyimə icazə verəsiniz."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: 26.12.2026", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_maddi_yardim",
            title = "Maddi yardım ərizəsi",
            subtitle = "Müəssisə rəhbərliyinə sosial dəstək müraciəti",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət rəhbəri", "Ad və soyad", "Səbəb"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = f["Şirkət rəhbəri"].orEmpty().ifBlank { "________________ MMC-nin direktoruna" }, isBold = true, alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = f["Ad və soyad"].orEmpty().ifBlank { "________________" } + " tərəfindən", alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = ""),
                        DocParagraph(text = "ƏRİZƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Xahiş edirəm, \"${f["Səbəb"].orEmpty().ifBlank { "müalicə/ailə xərcləri" }}\" ilə əlaqədar mənə birdəfəlik maddi yardım göstərilməsi barədə müvafiq göstəriş verəsiniz."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: 26.12.2026", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_tehsil_muraciet",
            title = "Universitet / Məktəb ərizəsi",
            subtitle = "Arayış, akademik məzuniyyət və ya qəbul müraciəti",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Təhsil müəssisəsi", "Tələbənin adı", "Qrup / İxtisas", "Müraciət mövzusu"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = f["Təhsil müəssisəsi"].orEmpty().ifBlank { "________________ Universitetinin rektoruna" }, isBold = true, alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = "${f["Qrup / İxtisas"].orEmpty().ifBlank { "Qrup ___" }} tələbəsi ${f["Tələbənin adı"].orEmpty().ifBlank { "________________" }}", alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = ""),
                        DocParagraph(text = "ƏRİZƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Xahiş edirəm, mənə ${f["Müraciət mövzusu"].orEmpty().ifBlank { "tələbə olmağım haqqında rəsmi arayış" }} təqdim edilməsinə göstəriş verəsiniz."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: 26.12.2026", isBold = true),
                    )
                )
            },
        ),

        // ==================== ETİBARNAMƏ & AKT (5) ====================
        DocTemplate(
            id = "az_etibarname",
            title = "Etibarnamə (Ümumi nümunə)",
            subtitle = "Təmsilçilik və sənəd təhvili üçün",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Etibar edən", "Etibar olunan", "Şəhər", "Tarix"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "ETİBARNAMƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "${f["Şəhər"].orEmpty().ifBlank { "Bakı şəhəri" }}, ${f["Tarix"].orEmpty().ifBlank { "26.12.2026" }}", alignment = ParagraphAlignment.CENTER, isItalic = true),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Mən, ${f["Etibar edən"].orEmpty().ifBlank { "________________ (FİN: _______)" }}, bu etibarnamə ilə ${f["Etibar olunan"].orEmpty().ifBlank { "________________ (FİN: _______)" }} şəxsini aşağıdakı işləri mənim adımdan görmək üçün vəkil edirəm:"),
                        DocParagraph(text = "Müvafiq dövlət və özəl qurumlarda məni təmsil etmək", isBullet = true),
                        DocParagraph(text = "Zəruri ərizə və arayışları təqdim etmək və təhvil almaq", isBullet = true),
                        DocParagraph(text = "Etibarnamə 1 (bir) il müddətinə qüvvədədir."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Etibar edənin imzası: _____________________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_avto_etibarname",
            title = "Avtomobil etibarnaməsi (Nümunə)",
            subtitle = "Nəqliyyat vasitəsinin idarə edilməsi üçün qaralama",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            isPro = true,
            placeholders = listOf("Sahibinin adı", "Sürücü adı", "Marka / Model", "Dövlət nömrəsi"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "NƏQLİYYAT VASİTƏSİ ÜÇÜN ETİBARNAMƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Mən, ${f["Sahibinin adı"].orEmpty().ifBlank { "________________" }}, mülkiyyətimdə olan ${f["Marka / Model"].orEmpty().ifBlank { "Toyota Corolla" }} (DQN: ${f["Dövlət nömrəsi"].orEmpty().ifBlank { "10-AA-000" }}) avtomobilini idarə etmək hüququnu ${f["Sürücü adı"].orEmpty().ifBlank { "________________" }} şəxsinə etibar edirəm."),
                        DocParagraph(text = "Qeyd: Rəsmi qüvvəyə minməsi üçün notariat və ya ASAN imza təsdiqi tövsiyə olunur.", isItalic = true, textColorHex = "64748B"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: 26.12.2026", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_tehvil_teslim",
            title = "Təhvil-təslim aktı",
            subtitle = "Avadanlıq, sənəd və ya əmlak təhvili üçün rəsmi akt",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Təhvil verən", "Təhvil alan", "Əmlak/Avadanlıq", "Tarix"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "TƏHVİL-TƏSLİM AKTI", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Bakı şəhəri • ${f["Tarix"].orEmpty().ifBlank { "26.12.2026" }}", alignment = ParagraphAlignment.CENTER, isItalic = true),
                        DocParagraph(text = "Təhvil verən: ${f["Təhvil verən"].orEmpty().ifBlank { "________________" }}", isBold = true),
                        DocParagraph(text = "Təhvil alan: ${f["Təhvil alan"].orEmpty().ifBlank { "________________" }}", isBold = true),
                        DocParagraph(text = "Aşağıdakı əmlak/sənədlər tam saz vəziyyətdə təhvil verildi və qəbul olundu:"),
                        DocParagraph(text = f["Əmlak/Avadanlıq"].orEmpty().ifBlank { "Noutbuk, şarj cihazı və xidməti sənədlər" }, isBullet = true),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Təhvil verən: ____________     Təhvil alan: ____________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_is_qebul_akti",
            title = "Görülmüş işlərin qəbulu aktı",
            subtitle = "Xidmət icrasını təsdiqləyən maliyyə aktı",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Sifarişçi", "İcraçı", "İşin adı", "Məbləğ (AZN)"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "GÖRÜLMÜŞ İŞLƏRİN QƏBULU AKTI", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Sifarişçi: ${f["Sifarişçi"].orEmpty().ifBlank { "________________ MMC" }}"),
                        DocParagraph(text = "İcraçı: ${f["İcraçı"].orEmpty().ifBlank { "________________" }}"),
                        DocParagraph(text = "İcra olunan iş: ${f["İşin adı"].orEmpty().ifBlank { "Layihə xidməti" }}", isBold = true),
                        DocParagraph(text = "Ümumi məbləğ: ${f["Məbləğ (AZN)"].orEmpty().ifBlank { "1200 AZN" }}"),
                        DocParagraph(text = "Tərəflərin keyfiyyət və müddət üzrə heç bir iradı yoxdur."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Sifarişçi: ____________     İcraçı: ____________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_itki_akti",
            title = "Zədələnmə / İtki aktı",
            subtitle = "Ofis və ya anbar inventar qeydiyyat aktı",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Komissiya sədri", "Əmlak adı", "Hadisə təsviri"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "ZƏDƏLƏNMƏ / İTKİ AKTI", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Komissiya sədri: ${f["Komissiya sədri"].orEmpty().ifBlank { "________________" }}"),
                        DocParagraph(text = "Əmlak: ${f["Əmlak adı"].orEmpty().ifBlank { "Ofis avadanlığı" }}", isBold = true),
                        DocParagraph(text = "Təsvir: ${f["Hadisə təsviri"].orEmpty().ifBlank { "Texniki nasazlıq qeydə alınmışdır." }}"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmzalar: ______________ / ______________", isBold = true),
                    )
                )
            },
        ),

        // ==================== MÜQAVİLƏ (6) ====================
        DocTemplate(
            id = "az_xidmet_muqavilesi",
            title = "Xidmət göstərmə müqaviləsi",
            subtitle = "Sərbəst iş və ya şirkət xidməti üçün qısa müqavilə",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            placeholders = listOf("Sifarişçi", "İcraçı", "Xidmət məbləği (AZN)", "Tarix"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "XİDMƏT GÖSTƏRMƏ MÜQAVİLƏSİ № 01", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Bakı şəhəri • ${f["Tarix"].orEmpty().ifBlank { "26.12.2026" }}", alignment = ParagraphAlignment.CENTER, isItalic = true),
                        DocParagraph(text = "1. Tərəflər", headingLevel = 2),
                        DocParagraph(text = "Sifarişçi: ${f["Sifarişçi"].orEmpty().ifBlank { "________________ MMC" }}. İcraçı: ${f["İcraçı"].orEmpty().ifBlank { "________________" }}."),
                        DocParagraph(text = "2. Qiymət və ödəniş", headingLevel = 2),
                        DocParagraph(text = "Xidmətin dəyəri ${f["Xidmət məbləği (AZN)"].orEmpty().ifBlank { "1500 AZN" }} təşkil edir. Ödəniş nağdsız qaydada aparılır."),
                        DocParagraph(text = "3. Yekun", headingLevel = 2),
                        DocParagraph(text = "Müqavilə imzalandığı gündən qüvvəyə minir və 2 nüsxədə tərtib olunur."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Sifarişçi: _______________     İcraçı: _______________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_icare_muqavilesi",
            title = "Mənzil icarə müqaviləsi",
            subtitle = "Fiziki şəxslər arasında yaşayış sahəsi icarəsi",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            placeholders = listOf("İcarəyə verən", "İcarəçi", "Ünvan", "Aylıq məbləğ"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "MƏNZİL İCARƏ MÜQAVİLƏSİ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "İcarəyə verən: ${f["İcarəyə verən"].orEmpty().ifBlank { "________________" }}", isBold = true),
                        DocParagraph(text = "İcarəçi: ${f["İcarəçi"].orEmpty().ifBlank { "________________" }}", isBold = true),
                        DocParagraph(text = "Ünvan: ${f["Ünvan"].orEmpty().ifBlank { "Bakı ş., ________________ küç." }}"),
                        DocParagraph(text = "1. Aylıq icarə haqqı ${f["Aylıq məbləğ"].orEmpty().ifBlank { "600 AZN" }} təşkil edir və hər ayın 5-nə qədər ödənilir."),
                        DocParagraph(text = "2. Kommunal xərclər İcarəçi tərəfindən ödənilir."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İcarəyə verən: ____________     İcarəçi: ____________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_avto_icare",
            title = "Avtomobil icarə müqaviləsi",
            subtitle = "Qısa və ya uzunmüddətli nəqliyyat icarəsi",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            isPro = true,
            placeholders = listOf("İcarəyə verən", "İcarəçi", "Avtomobil", "Günlük/Aylıq məbləğ"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "AVTOMOBİL İCARƏ MÜQAVİLƏSİ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "İcarəyə verən: ${f["İcarəyə verən"].orEmpty().ifBlank { "________________" }}"),
                        DocParagraph(text = "İcarəçi: ${f["İcarəçi"].orEmpty().ifBlank { "________________" }}"),
                        DocParagraph(text = "Nəqliyyat vasitəsi: ${f["Avtomobil"].orEmpty().ifBlank { "________________" }}", isBold = true),
                        DocParagraph(text = "Ödəniş şərti: ${f["Günlük/Aylıq məbləğ"].orEmpty().ifBlank { "50 AZN / gün" }}"),
                        DocParagraph(text = "İcarəçi avtomobili təhvil aldığı texniki vəziyyətdə geri qaytarmalıdır."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmzalar: ____________     ____________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_emek_muqavilesi",
            title = "Əmək müqaviləsi (Qısa forma)",
            subtitle = "İşəgötürən və işçi arasında baza razılaşma",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            isPro = true,
            placeholders = listOf("İşəgötürən", "İşçi", "Vəzifə", "Aylıq maaş"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "ƏMƏK MÜQAVİLƏSİ (Nümunə)", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "İşəgötürən: ${f["İşəgötürən"].orEmpty().ifBlank { "________________ MMC" }}", isBold = true),
                        DocParagraph(text = "İşçi: ${f["İşçi"].orEmpty().ifBlank { "________________" }}", isBold = true),
                        DocParagraph(text = "Vəzifə: ${f["Vəzifə"].orEmpty().ifBlank { "________________" }}"),
                        DocParagraph(text = "Aylıq əmək haqqı: ${f["Aylıq maaş"].orEmpty().ifBlank { "1200 AZN" }}"),
                        DocParagraph(text = "İş qrafiki: Həftədə 5 gün, 09:00–18:00. İllik məzuniyyət: 21 təqvim günü."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İşəgötürən: ____________     İşçi: ____________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_alqi_satqi",
            title = "Alqı-satqı müqaviləsi",
            subtitle = "Əşya, texnika və ya məhsul satışı üçün razılaşma",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            placeholders = listOf("Satıcı", "Alıcı", "Məhsul", "Qiymət (AZN)"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "ALQI-SATQI MÜQAVİLƏSİ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Satıcı: ${f["Satıcı"].orEmpty().ifBlank { "________________" }}"),
                        DocParagraph(text = "Alıcı: ${f["Alıcı"].orEmpty().ifBlank { "________________" }}"),
                        DocParagraph(text = "Satılan məhsul: ${f["Məhsul"].orEmpty().ifBlank { "________________" }}", isBold = true),
                        DocParagraph(text = "Qiyməti: ${f["Qiymət (AZN)"].orEmpty().ifBlank { "____ AZN" }}"),
                        DocParagraph(text = "Ödəniş tam icra edildikdən sonra mülkiyyət hüququ Alıcıya keçir."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Satıcı: ____________     Alıcı: ____________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_borc_muqavilesi",
            title = "Borc müqaviləsi (Təsdiq)",
            subtitle = "Fiziki şəxslər arasında qaytarılma şərti ilə borc",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            placeholders = listOf("Borc verən", "Borc alan", "Məbləğ", "Qaytarılma tarixi"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "BORC MÜQAVİLƏSİ", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Mən, ${f["Borc alan"].orEmpty().ifBlank { "________________" }}, ${f["Borc verən"].orEmpty().ifBlank { "________________" }} şəxsindən ${f["Məbləğ"].orEmpty().ifBlank { "____ AZN" }} məbləğində faizsiz borc aldım."),
                        DocParagraph(text = "Qaytarılma tarixi: ${f["Qaytarılma tarixi"].orEmpty().ifBlank { "__.__.2027" }}", isBold = true),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Borc verən: ____________     Borc alan: ____________", isBold = true),
                    )
                )
            },
        ),

        // ==================== MALİYYƏ & CƏDVƏLLƏR (6) ====================
        DocTemplate(
            id = "az_ayliq_budce",
            title = "Aylıq büdcə planı",
            subtitle = "Avtomatik =SUM formula və qrafik hazır cədvəl",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Büdcə",
                    rows = listOf(
                        listOf("Kateqoriya", "Plan (AZN)", "Fakt (AZN)", "Fərq", "Qeyd"),
                        listOf("Kirayə", "650", "640", "=B2-C2", "Ödənildi"),
                        listOf("Ərzaq", "450", "485", "=B3-C3", "Aylıq"),
                        listOf("Nəqliyyat", "120", "110", "=B4-C4", "Kart"),
                        listOf("İnternet", "65", "65", "=B5-C5", "Sabit"),
                        listOf("Digər", "200", "175", "=B6-C6", "Təxmini"),
                        listOf("CƏMİ", "=SUM(B2:B6)", "=SUM(C2:C6)", "=SUM(D2:D6)", "Avtomatik"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_hesab_faktura",
            title = "Hesab-faktura blankı",
            subtitle = "Məhsul/xidmət siyahısı və ƏDV hesablaması",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Faktura",
                    rows = listOf(
                        listOf("Məhsul / Xidmət", "Miqdar", "Qiymət", "Məbləğ", "Status"),
                        listOf("Dizayn xidməti", "1", "450", "=B2*C2", "Hazır"),
                        listOf("Mobil yeniləmə", "2", "300", "=B3*C3", "İcrada"),
                        listOf("Texniki dəstək", "5", "40", "=B4*C4", "Aylıq"),
                        listOf("Ümumi", "", "", "=SUM(D2:D4)", "AZN"),
                        listOf("ƏDV (18%)", "", "", "=ROUND(D5*0.18,2)", "Hesablandı"),
                        listOf("YEKUN", "", "", "=D5+D6", "Ödənişə"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_maas_hesablama",
            title = "Əmək haqqı cədvəli",
            subtitle = "=IF, =ROUND və vergi/DSMF hesablamalı",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Maaş",
                    rows = listOf(
                        listOf("Əməkdaş", "Brüt", "DSMF (3%)", "İcbari (2%)", "Xalis"),
                        listOf("Kamran Əliyev", "1500", "=ROUND(B2*0.03,2)", "=ROUND(B2*0.02,2)", "=B2-C2-D2"),
                        listOf("Nigar Həsənova", "1200", "=ROUND(B3*0.03,2)", "=ROUND(B3*0.02,2)", "=B3-C3-D3"),
                        listOf("Tural Qasımov", "950", "=ROUND(B4*0.03,2)", "=ROUND(B4*0.02,2)", "=B4-C4-D4"),
                        listOf("CƏMİ", "=SUM(B2:B4)", "=SUM(C2:C4)", "=SUM(D2:D4)", "=SUM(E2:E4)"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_satis_hesabati",
            title = "Aylıq satış hesabatı (Qrafikli)",
            subtitle = "Sütun/xətt qrafiki üçün ideal satış datası",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Satış",
                    headerColorHex = "1D4ED8",
                    rows = listOf(
                        listOf("Ay", "Satış (AZN)", "Xərc (AZN)", "Mənfəət", "Hədəf"),
                        listOf("Sentyabr", "4200", "2800", "=B2-C2", "=IF(B2>=4000,\"OK\",\"Aşağı\")"),
                        listOf("Oktyabr", "5100", "3100", "=B3-C3", "=IF(B3>=4000,\"OK\",\"Aşağı\")"),
                        listOf("Noyabr", "4850", "2950", "=B4-C4", "=IF(B4>=4000,\"OK\",\"Aşağı\")"),
                        listOf("Dekabr", "6400", "3400", "=B5-C5", "=IF(B5>=4000,\"OK\",\"Aşağı\")"),
                        listOf("CƏMİ", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)", "=MEDIAN(B2:B5)"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_anbar_siyahisi",
            title = "Anbar və məhsul siyahısı",
            subtitle = "Stok sayı və ümumi dəyər hesabı",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Anbar",
                    rows = listOf(
                        listOf("Məhsul", "Stok", "Vahid qiymət", "Ümumi dəyər"),
                        listOf("A4 kağız (qutu)", "24", "48", "=B2*C2"),
                        listOf("Toner kartric", "8", "65", "=B3*C3"),
                        listOf("Qovluq dəsti", "35", "12", "=B4*C4"),
                        listOf("CƏMİ", "=SUM(B2:B4)", "", "=SUM(D2:D4)"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_xerc_jurnali_csv",
            title = "Gündəlik xərc uçotu (CSV)",
            subtitle = "Yüngül CSV formatında sürətli hesabat",
            category = TemplateCategory.FINANCE,
            format = DocFormat.CSV,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "CSV",
                    rows = listOf(
                        listOf("Tarix", "Təsvir", "Kateqoriya", "Məbləğ"),
                        listOf("24.12.2026", "Ofis ləvazimatı", "İş", "48"),
                        listOf("25.12.2026", "Taksi", "Nəqliyyat", "12"),
                        listOf("26.12.2026", "Nahar", "Qida", "18"),
                        listOf("Cəmi", "", "", "=SUM(D2:D4)"),
                    ),
                )
            },
        ),

        // ==================== CV & TƏQDİMAT (5) ====================
        DocTemplate(
            id = "az_cv",
            title = "Peşəkar CV (Azərbaycan)",
            subtitle = "Müasir, oxunaqlı işə müraciət tərcümeyi-halı",
            category = TemplateCategory.CAREER,
            format = DocFormat.DOCX,
            placeholders = listOf("Ad və soyad", "Vəzifə", "Email", "Telefon"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = f["Ad və soyad"].orEmpty().ifBlank { "Aydın Məmmədov" }, headingLevel = 1),
                        DocParagraph(text = "${f["Vəzifə"].orEmpty().ifBlank { "Layihə Meneceri" }} • ${f["Telefon"].orEmpty().ifBlank { "+994 50 000 00 00" }} • ${f["Email"].orEmpty().ifBlank { "aydin@example.az" }}", isItalic = true),
                        DocParagraph(text = "QISA XÜLASƏ", headingLevel = 2),
                        DocParagraph(text = "Komanda idarəetməsi və məhsul inkişafı üzrə 4 ildən artıq təcrübəyə malik mütəxəssis."),
                        DocParagraph(text = "İŞ TƏCRÜBƏSİ", headingLevel = 2),
                        DocParagraph(text = "Kreativ Texnologiya MMC — Layihə Koordinatoru (2023–2026)", isBold = true),
                        DocParagraph(text = "12+ layihənin vaxtında təhvil verilməsi", isBullet = true),
                        DocParagraph(text = "Müştəri ünsiyyəti və texniki tapşırıqların hazırlanması", isBullet = true),
                        DocParagraph(text = "TƏHSİL & DİLLƏR", headingLevel = 2),
                        DocParagraph(text = "Bakı Dövlət Universiteti — Bakalavr • Azərbaycan, İngilis (B2), Türk"),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_tercumeyi_hal",
            title = "Klassik Tərcümeyi-hal",
            subtitle = "Dövlət qurumlarına müraciət üçün ənənəvi forma",
            category = TemplateCategory.CAREER,
            format = DocFormat.DOCX,
            placeholders = listOf("Ad, soyad, ata adı", "Doğum tarixi və yeri", "Təhsil"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = "TƏRCÜMEYİ-HAL", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "Mən, ${f["Ad, soyad, ata adı"].orEmpty().ifBlank { "________________" }}, ${f["Doğum tarixi və yeri"].orEmpty().ifBlank { "__.__.____ tarixində Bakı şəhərində" }} anadan olmuşam."),
                        DocParagraph(text = "Təhsil: ${f["Təhsil"].orEmpty().ifBlank { "Ali təhsil almışam." }}"),
                        DocParagraph(text = "Ailə vəziyyətim: ____________. Cinayət məsuliyyətinə cəlb olunmamışam."),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________     Tarix: 26.12.2026", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_izahat_mektubu",
            title = "İzahat məktubu",
            subtitle = "Gecikmə və ya daxili hadisə üçün rəsmi izahat",
            category = TemplateCategory.CAREER,
            format = DocFormat.DOCX,
            placeholders = listOf("Rəhbər", "Ad və soyad", "Tarix", "İzahat mətni"),
            docxBuilder = { f ->
                DocxContent(
                    listOf(
                        DocParagraph(text = f["Rəhbər"].orEmpty().ifBlank { "________________ MMC-nin direktoruna" }, isBold = true, alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = f["Ad və soyad"].orEmpty().ifBlank { "________________" } + " tərəfindən", alignment = ParagraphAlignment.RIGHT),
                        DocParagraph(text = "İZAHAT", headingLevel = 1, alignment = ParagraphAlignment.CENTER),
                        DocParagraph(text = "${f["Tarix"].orEmpty().ifBlank { "26.12.2026" }} tarixində baş vermiş hadisə ilə bağlı bildirirəm ki, ${f["İzahat mətni"].orEmpty().ifBlank { "nəqliyyat sıxlığı səbəbindən işə 25 dəqiqə gecikmişəm. Gələcəkdə təkrar olunmayacağına zəmanət verirəm." }}"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İmza: _______________", isBold = true),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_biznes_teqdimat",
            title = "Rəsmi Biznes Təqdimatı",
            subtitle = "4 sxemli slayd — proses, 2 sütun və statistika",
            category = TemplateCategory.CAREER,
            format = DocFormat.PPTX,
            pptxBuilder = {
                PptxContent(
                    slides = listOf(
                        SlideItem(
                            title = "Layihə Təqdimatı 2026",
                            body = "QuadDoc Mobile Office • Strategiya və Hədəflər\nBakı • Dekabr 2026",
                            notes = "Giriş və salamlama.",
                            palette = SlidePalette.SAPPHIRE,
                            layout = SlideLayout.STANDARD,
                        ),
                        SlideItem(
                            title = "Problem vs Həll",
                            body = "Mövcud vəziyyət:\n• Ağır ofis tətbiqləri\n• İnternet tələbi\n• Azərbaycan blanklarının yoxluğu",
                            secondaryBody = "QuadDoc həlli:\n• Yüngül oflayn mühərrik\n• 29+ yerli rəsmi şablon\n• Birbaşa imza və PDF alətləri",
                            palette = SlidePalette.PAPER,
                            layout = SlideLayout.TWO_COLUMN,
                        ),
                        SlideItem(
                            title = "İş Prosesi",
                            body = "Şablonu seç\nMəlumatları doldur\nİmza və möhür vur\nPDF olaraq paylaş",
                            palette = SlidePalette.EMERALD,
                            layout = SlideLayout.PROCESS_STEPS,
                        ),
                        SlideItem(
                            title = "Əsas Göstəricilər",
                            body = "+42% Sürətli iş\n29+ Rəsmi blank\n100% Oflayn məxfilik\n0 AZN Su nişanı",
                            palette = SlidePalette.SUNSET,
                            layout = SlideLayout.STAT_CARDS,
                        ),
                    )
                )
            },
        ),
        DocTemplate(
            id = "az_layihe_hesabati_pptx",
            title = "Aylıq Hesabat Təqdimatı",
            subtitle = "Komanda və rəhbərlik üçün qısa nəticə slaydları",
            category = TemplateCategory.CAREER,
            format = DocFormat.PPTX,
            pptxBuilder = {
                PptxContent(
                    slides = listOf(
                        SlideItem(
                            title = "Dekabr 2026 Hesabatı",
                            body = "Komanda nəticələri, büdcə və növbəti rübün planı",
                            palette = SlidePalette.SLATE,
                            layout = SlideLayout.STANDARD,
                        ),
                        SlideItem(
                            title = "Qazanılan Nəticələr",
                            body = "18 Layihə bitdi\n98% Müştəri məmnuniyyəti\n+24% Gəlir artımı",
                            palette = SlidePalette.EMERALD,
                            layout = SlideLayout.STAT_CARDS,
                        ),
                        SlideItem(
                            title = "Növbəti Addımlar",
                            body = "Yeni tərəfdaşlıqlar\nMobil versiyanın inkişafı\nMüştəri dəstəyinin gücləndirilməsi",
                            palette = SlidePalette.SAPPHIRE,
                            layout = SlideLayout.PROCESS_STEPS,
                        ),
                    )
                )
            },
        ),
    )

    fun byCategory(category: TemplateCategory): List<DocTemplate> =
        if (category == TemplateCategory.ALL) all else all.filter { it.category == category }
}
