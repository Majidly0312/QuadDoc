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
    LEGAL("Akt & Protokol"),
    CONTRACTS("Müqavilələr"),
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

private fun blank(v: String?, fallback: String): String =
    v?.trim().orEmpty().ifBlank { fallback }

private fun officialDateLine(date: String): String =
    if (date.isBlank()) "\"___\" ____________ 202__-ci il" else date

object AzerbaijaniTemplates {

    val all: List<DocTemplate> = listOf(
        // ==================== ƏRİZƏLƏR (7) ====================
        DocTemplate(
            id = "az_ise_qebul",
            title = "İşə qəbul ərizəsi",
            subtitle = "AR Əmək Məcəlləsinə uyğun rəsmi işə qəbul blankı",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət və rəhbər", "Ad, soyad, ata adı", "Ünvan və telefon", "Vəzifə", "Sınaq müddəti", "Tarix"),
            docxBuilder = { f ->
                val company = blank(f["Şirkət və rəhbər"], "«____________» MMC-nin direktoruna\ncənab ______________________")
                val person = blank(f["Ad, soyad, ata adı"], "______________________________")
                val contact = blank(f["Ünvan və telefon"], "Bakı ş., ____________, tel: +994 __ ___ __ __")
                val role = blank(f["Vəzifə"], "________________")
                val trial = blank(f["Sınaq müddəti"], "3 (üç) ay sınaq müddəti ilə")
                val date = officialDateLine(f["Tarix"].orEmpty())
                DocxContent(
                    listOf(
                        DocParagraph(text = company, isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$person tərəfindən", alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = contact, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 11),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Ə R İ Z Ə", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    Xahiş edirəm, məni rəhbərlik etdiyiniz «____________» MMC-də \"$role\" vəzifəsinə $trial işə qəbul edəsiniz. Müəssisənin daxili əmək intizamı qaydaları və vəzifə təlimatı ilə tanışam.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Ərizəyə əlavə olunan sənədlər:", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Şəxsiyyət vəsiqəsinin surəti;", isNumbered = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Ali / orta ixtisas təhsili haqqında diplomun surəti;", isNumbered = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Əmək kitabçasının surəti (mövcud olduqda) və CV;", isNumbered = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "3×4 sm ölçüdə 2 ədəd rəngli fotoşəkil.", isNumbered = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tarix: $date", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İmza: ___________________ / $person /", isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_mezuniyyet",
            title = "Əmək məzuniyyəti ərizəsi",
            subtitle = "Maddə 114 — əsas və əlavə məzuniyyət blankı",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət və rəhbər", "Ad, soyad, ata adı", "Vəzifə", "Başlama tarixi", "Gün sayı", "İş ili"),
            docxBuilder = { f ->
                val company = blank(f["Şirkət və rəhbər"], "«____________» MMC-nin direktoruna")
                val person = blank(f["Ad, soyad, ata adı"], "______________________________")
                val role = blank(f["Vəzifə"], "________________")
                val start = blank(f["Başlama tarixi"], "\"___\" ____________ 202__-ci il")
                val days = blank(f["Gün sayı"], "30 (otuz)")
                val workYear = blank(f["İş ili"], "2025–2026")
                DocxContent(
                    listOf(
                        DocParagraph(text = company, isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$role vəzifəsində çalışan", alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$person tərəfindən", alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Ə R İ Z Ə", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    AR Əmək Məcəlləsinin 114-cü maddəsinə əsasən, xahiş edirəm mənə $workYear-ci iş ilinə görə $start tarixindən etibarən $days təqvim günü müddətinə növbəti əmək məzuniyyəti verəsiniz.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    Məzuniyyət müddətində xidməti öhdəliklərimin icrası razılaşdırılmış əvəzedici əməkdaşa tapşırılmışdır.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tarix: \"___\" ____________ 202__-ci il", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İmza: ___________________ / $person /", isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Rəhbərin dərkənarı: ____________________________  İmza: __________", isItalic = true, fontSizeSp = 11, fontFamily = "Serif"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_odenissiz_mezuniyyet",
            title = "Ödənişsiz məzuniyyət ərizəsi",
            subtitle = "Maddə 128/130 — ailə və şəxsi səbəblərlə blank",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət və rəhbər", "Ad, soyad, ata adı", "Vəzifə", "Başlama tarixi", "Müddət", "Səbəb"),
            docxBuilder = { f ->
                val company = blank(f["Şirkət və rəhbər"], "«____________» MMC-nin direktoruna")
                val person = blank(f["Ad, soyad, ata adı"], "______________________________")
                val role = blank(f["Vəzifə"], "________________")
                val start = blank(f["Başlama tarixi"], "\"___\" ____________ 202__-ci il")
                val duration = blank(f["Müddət"], "7 (yeddi) təqvim günü")
                val reason = blank(f["Səbəb"], "ailə vəziyyəti ilə əlaqədar")
                DocxContent(
                    listOf(
                        DocParagraph(text = company, isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$role, $person tərəfindən", alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Ə R İ Z Ə", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    AR Əmək Məcəlləsinin 128-ci (və ya 130-cu) maddəsinə əsasən, $reason xahiş edirəm mənə $start tarixindən etibarən $duration müddətinə ödənişsiz məzuniyyət verəsiniz.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tarix: \"___\" ____________ 202__-ci il", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İmza: ___________________ / $person /", isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_isden_cixma",
            title = "İşdən çıxma ərizəsi (Maddə 69)",
            subtitle = "1 təqvim ayı qabaqcadan xəbərdarlıq qaydası ilə",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət və rəhbər", "Ad, soyad, ata adı", "Vəzifə", "Son iş günü", "Tarix"),
            docxBuilder = { f ->
                val company = blank(f["Şirkət və rəhbər"], "«____________» MMC-nin direktoruna")
                val person = blank(f["Ad, soyad, ata adı"], "______________________________")
                val role = blank(f["Vəzifə"], "________________")
                val lastDay = blank(f["Son iş günü"], "\"___\" ____________ 202__-ci il")
                val date = officialDateLine(f["Tarix"].orEmpty())
                DocxContent(
                    listOf(
                        DocParagraph(text = company, isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$role vəzifəsində çalışan", alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$person tərəfindən", alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Ə R İ Z Ə", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    AR Əmək Məcəlləsinin 69-cu maddəsinin 1-ci hissəsinə uyğun olaraq, bir təqvim ayı qabaqcadan yazılı xəbərdarlıq etməklə, xahiş edirəm öz xahişimlə $lastDay tarixindən etibarən mənimlə bağlanmış əmək müqaviləsinə xitam verəsiniz.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    İşdən azad edilərkən son haqq-hesabın ödənilməsini və əmək kitabçamın (elektron bildirişin) təqdim olunmasını xahiş edirəm.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tarix: $date", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İmza: ___________________ / $person /", isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_izahat",
            title = "Rəsmi izahat blankı",
            subtitle = "Gecikmə, işburaxma və ya xidməti məsələ üzrə",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Rəhbər", "Ad, soyad, ata adı", "Vəzifə", "Hadisə tarixi", "Səbəb"),
            docxBuilder = { f ->
                val boss = blank(f["Rəhbər"], "«____________» MMC-nin direktoruna")
                val person = blank(f["Ad, soyad, ata adı"], "______________________________")
                val role = blank(f["Vəzifə"], "________________")
                val incident = blank(f["Hadisə tarixi"], "\"___\" ____________ 202__-ci il")
                val reason = blank(f["Səbəb"], "________________________________________")
                DocxContent(
                    listOf(
                        DocParagraph(text = boss, isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$role, $person tərəfindən", alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İ Z A H A T", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    Bildirirəm ki, $incident tarixində baş vermiş hadisə (işə gecikmə / xidməti pozuntu) aşağıdakı səbəbdən yaranmışdır:",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = "    $reason", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    Gələcəkdə belə halların təkrarlanmaması üçün zəruri tədbirlər görəcəyimi və əmək intizamına ciddi əməl edəcəyimi öhdəmə götürürəm.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tarix: \"___\" ____________ 202__-ci il", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İmza: ___________________ / $person /", isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_sikayet_muraciet",
            title = "Rəsmi şikayət / müraciət",
            subtitle = "Vətəndaşların müraciətləri haqqında Qanuna uyğun",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Qurum / Rəhbər", "Ad, soyad, ata adı", "Ünvan və telefon", "Müraciətin məzmunu"),
            docxBuilder = { f ->
                val org = blank(f["Qurum / Rəhbər"], "________________________ rəhbərliyinə")
                val person = blank(f["Ad, soyad, ata adı"], "______________________________")
                val contact = blank(f["Ünvan və telefon"], "Ünvan: ____________, Tel: +994 __ ___ __ __")
                val content = blank(f["Müraciətin məzmunu"], "________________________________________")
                DocxContent(
                    listOf(
                        DocParagraph(text = org, isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$person tərəfindən", alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = contact, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 11),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Ə R İ Z Ə   (Ş İ K A Y Ə T)", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "    $content", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    “Vətəndaşların müraciətləri haqqında” AR Qanununa əsasən, müraciətimə qanunvericiliklə müəyyən edilmiş müddətdə baxılmasını və nəticəsi barədə mənə yazılı məlumat verilməsini xahiş edirəm.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tarix: \"___\" ____________ 202__-ci il", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İmza: ___________________ / $person /", isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_resmi_mektub",
            title = "Rəsmi işgüzar məktub",
            subtitle = "Blank başlıqlı, № və tarix xanalı rəsmi məktub",
            category = TemplateCategory.APPLICATIONS,
            format = DocFormat.DOCX,
            placeholders = listOf("Göndərən şirkət", "Qəbul edən", "Mövzu", "Mətn"),
            docxBuilder = { f ->
                val sender = blank(f["Göndərən şirkət"], "«____________» MMC  |  VÖEN: ____________")
                val receiver = blank(f["Qəbul edən"], "«____________» MMC-nin rəhbərliyinə")
                val subject = blank(f["Mövzu"], "Əməkdaşlıq və sənəd təqdimatı barədə")
                val body = blank(f["Mətn"], "Hörmətli həmkarlar, bu məktubla sizə bildiririk ki...")
                DocxContent(
                    listOf(
                        DocParagraph(text = sender, headingLevel = 2, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif", textColorHex = "14532D"),
                        DocParagraph(text = "Ünvan: Bakı ş., ________________  |  Tel: +994 12 ___ __ __  |  E-poçt: info@____.az", alignment = ParagraphAlignment.CENTER, fontSizeSp = 10, textColorHex = "475569"),
                        DocParagraph(text = "──────────────────────────────────────────────", alignment = ParagraphAlignment.CENTER, textColorHex = "16A34A"),
                        DocParagraph(text = "№ ______ / 2026                                          Tarix: \"___\" ____________ 202__-ci il", fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Kimə: $receiver", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Mövzu: $subject", isBold = true, isItalic = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Hörmətli rəhbərlik,", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "    $body", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Hörmətlə,", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Direktor: ___________________        M.Y.", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),

        // ==================== ETİBARNAMƏ, AKT & PROTOKOL (6) ====================
        DocTemplate(
            id = "az_etibarname",
            title = "Ümumi etibarnamə",
            subtitle = "ŞV seriya/№, VÖEN, səlahiyyət və M.Y. xanalı",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət adı və VÖEN", "Etibar olunan şəxs", "ŞV seriya və nömrəsi", "Səlahiyyət", "Qüvvədə olma müddəti"),
            docxBuilder = { f ->
                val company = blank(f["Şirkət adı və VÖEN"], "«____________» MMC (VÖEN: ____________)")
                val delegate = blank(f["Etibar olunan şəxs"], "______________________________")
                val idInfo = blank(f["ŞV seriya və nömrəsi"], "AA № ________, FİN: _______, ASAN Xidmət tərəfindən verilmiş")
                val scope = blank(f["Səlahiyyət"], "mal-material dəyərlilərini qəbul etmək, müqavilə və aktları imzalamaq")
                val valid = blank(f["Qüvvədə olma müddəti"], "\"___\" ____________ 202__-ci il tarixinədək")
                DocxContent(
                    listOf(
                        DocParagraph(text = "E T İ B A R N A M Ə   № ______", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "Bakı şəhəri                                                    \"___\" ____________ 202__-ci il", fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    Nizamnamə əsasında fəaliyyət göstərən $company bu etibarnamə ilə vətəndaş $delegate (şəxsiyyət vəsiqəsi: $idInfo) şəxsinə müəssisə adından aşağıdakı səlahiyyətləri həyata keçirmək hüququ verir:",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Səlahiyyətin həcmi: $scope.", isBold = true, alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "    Etibarnamə üzrə verilən səlahiyyətlər üçüncü şəxslərə ötürülə bilməz (etibaretmə hüququ yoxdur).", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 11),
                        DocParagraph(text = "    Etibar olunan şəxsin imza nümunəsi: ___________________ (təsdiq edilir).", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "    Etibarnamə $valid qüvvədədir.", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Rəhbər: ___________________      M.Y.", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Baş mühasib: ___________________", fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_tehvil_teslim",
            title = "Təhvil-təslim aktı",
            subtitle = "2 nüsxədə, siyahı, texniki vəziyyət və irad xanalı",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Təhvil verən", "Təhvil alan", "Əşya / Xidmət siyahısı", "Vəziyyət qeydi"),
            docxBuilder = { f ->
                val from = blank(f["Təhvil verən"], "______________________________")
                val to = blank(f["Təhvil alan"], "______________________________")
                val items = blank(f["Əşya / Xidmət siyahısı"], "1. Noutbuk Dell Latitude — 1 ədəd\n2. Enerji bloku — 1 ədəd")
                val cond = blank(f["Vəziyyət qeydi"], "Qənaətbəxşdir, iradlar yoxdur")
                DocxContent(
                    listOf(
                        DocParagraph(text = "TƏHVİL-TƏSLİM AKTI  № ______", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "Bakı şəhəri                                                    \"___\" ____________ 202__-ci il", fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    Biz, aşağıda imza edənlər — bir tərəfdən təhvil verən $from, digər tərəfdən təhvil alan $to, bu aktı tərtib edərək təsdiq edirik ki, aşağıdakı siyahıda göstərilən əşya (və ya yerinə yetirilmiş iş/xidmət) tam şəkildə təhvil verilmiş və qəbul edilmişdir:",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Təhvil verilən aktivlərin / işlərin siyahısı:", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = items, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Texniki vəziyyət / keyfiyyət: $cond.", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "    Bu akt eyni hüquqi qüvvəyə malik 2 (iki) nüsxədə tərtib edilmişdir — hər tərəfdə 1 nüsxə saxlanılır.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 11),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Təhvil verdi: ___________________       Təhvil aldı: ___________________", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "M.Y.                                                   M.Y.", isItalic = true, fontFamily = "Serif", fontSizeSp = 11),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_protokol",
            title = "Komissiyanın iclas protokolu",
            subtitle = "Sədr, katib, üzvlər, gündəlik və qərar strukturu",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Təşkilat", "Sədr", "Katib", "İştirakçılar", "Gündəlik", "Qərar"),
            docxBuilder = { f ->
                val org = blank(f["Təşkilat"], "«____________» MMC")
                val chair = blank(f["Sədr"], "______________________")
                val secretary = blank(f["Katib"], "______________________")
                val members = blank(f["İştirakçılar"], "________________, ________________, ________________")
                val agenda = blank(f["Gündəlik"], "________________________________________")
                val decision = blank(f["Qərar"], "________________________________________")
                DocxContent(
                    listOf(
                        DocParagraph(text = "$org", headingLevel = 2, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "İCLAS PROTOKOLU  № ______", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "Bakı şəhəri                                                    \"___\" ____________ 202__-ci il", fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İştirak edənlər:", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İclasın sədri: $chair", isBullet = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İclasın katibi: $secretary", isBullet = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Üzvlər: $members", isBullet = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "GÜNDƏLİKDƏKİ MƏSƏLƏ:", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "1. $agenda", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "DİNLƏNDİ:", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "    Gündəlikdə duran məsələ üzrə məruzəçinin çıxışı dinlənildi və iştirakçılar arasında geniş müzakirə aparıldı.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "QƏRAR ALINDI (səsvermə: lehinə ___, əleyhinə ___, bitərəf ___):", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "1. $decision", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Sədr: ___________________            Katib: ___________________", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_arayis",
            title = "İş yerindən arayış",
            subtitle = "Bank, səfirlik və dövlət qurumları üçün blank",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət adı və VÖEN", "Əməkdaş", "Vəzifə", "Başlama tarixi", "Aylıq maaş", "Təqdimat yeri"),
            docxBuilder = { f ->
                val company = blank(f["Şirkət adı və VÖEN"], "«____________» MMC (VÖEN: ____________)")
                val emp = blank(f["Əməkdaş"], "______________________________")
                val role = blank(f["Vəzifə"], "________________")
                val start = blank(f["Başlama tarixi"], "__.__.202__")
                val salary = blank(f["Aylıq maaş"], "_______ AZN (vergilər çıxılmadan)")
                val dest = blank(f["Təqdimat yeri"], "tələb olunan yerə")
                DocxContent(
                    listOf(
                        DocParagraph(text = company, headingLevel = 2, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "Çıxış № ______                                               \"___\" ____________ 202__-ci il", fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "A R A Y I Ş", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    Verilir ondan ötrü ki, vətəndaş $emp həqiqətən $start tarixindən etibarən $company müəssisəsində \"$role\" vəzifəsində çalışır. Onun orta aylıq əmək haqqı $salary təşkil edir.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    Arayış $dest təqdim edilmək üçün verilmişdir.",
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Direktor: ___________________        M.Y.", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Baş mühasib: ___________________", fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_xasiyyetname",
            title = "Rəsmi xasiyyətnamə",
            subtitle = "İş və ya təhsil müəssisəsi üçün qiymətləndirmə blankı",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            placeholders = listOf("Şirkət / Qurum", "Ad, soyad, ata adı", "Vəzifə", "Müddət", "Müsbət cəhətlər"),
            docxBuilder = { f ->
                val org = blank(f["Şirkət / Qurum"], "«____________» MMC")
                val person = blank(f["Ad, soyad, ata adı"], "______________________________")
                val role = blank(f["Vəzifə"], "________________")
                val period = blank(f["Müddət"], "202__–202__")
                val traits = blank(f["Müsbət cəhətlər"], "məsuliyyətli, təşəbbüskar, kollektivlə işləmə bacarığı yüksək")
                DocxContent(
                    listOf(
                        DocParagraph(text = org, headingLevel = 2, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "X A S İ Y Y Ə T N A M Ə", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(
                            text = "    $person $period-ci illər ərzində $org müəssisəsində \"$role\" vəzifəsində çalışmışdır. Fəaliyyəti dövründə özünü $traits əməkdaş kimi göstərmiş, tapşırıqları vaxtında və keyfiyyətlə icra etmişdir.",
                            alignment = ParagraphAlignment.JUSTIFY,
                            fontFamily = "Serif",
                            fontSizeSp = 12,
                        ),
                        DocParagraph(text = ""),
                        DocParagraph(text = "    Xasiyyətnamə tələb olunan yerə təqdim etmək üçün verilmişdir.", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tarix: \"___\" ____________ 202__-ci il", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Direktor: ___________________        M.Y.", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_defternot_ezamiyyet",
            title = "Ezamiyyət əmri blankı",
            subtitle = "Daxili kadr əmri №, müddət və ezamiyyət xərcləri",
            category = TemplateCategory.LEGAL,
            format = DocFormat.DOCX,
            isPro = true,
            placeholders = listOf("Şirkət adı", "Əməkdaş", "Vəzifə", "Məkan", "Müddət", "Məqsəd"),
            docxBuilder = { f ->
                val company = blank(f["Şirkət adı"], "«____________» MMC")
                val emp = blank(f["Əməkdaş"], "______________________________")
                val role = blank(f["Vəzifə"], "________________")
                val city = blank(f["Məkan"], "Gəncə şəhəri")
                val dur = blank(f["Müddət"], "__.__.202__ – __.__.202__ (__ gün)")
                val goal = blank(f["Məqsəd"], "tərəfdaş şirkətlə işgüzar danışıqlar")
                DocxContent(
                    listOf(
                        DocParagraph(text = "$company", headingLevel = 2, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "Ə M R   № ______-K", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "Bakı şəhəri                                                    \"___\" ____________ 202__-ci il", fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Ezamiyyətə göndərilmə haqqında", isBold = true, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "    İstehsalat zərurəti ilə əlaqədar olaraq ƏMR EDİRƏM:", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "$role $emp $dur tarixlərində $goal məqsədilə $city-nə ezamiyyətə göndərilsin.", isNumbered = true, alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Baş mühasibə tapşırılsın ki, ezamiyyət xərcləri AR Nazirlər Kabinetinin müəyyən etdiyi normalara uyğun ödənilsin.", isNumbered = true, alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Direktor: ___________________        M.Y.", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Əmrlə tanış oldum: ___________________ ($emp)", isItalic = true, fontFamily = "Serif", fontSizeSp = 11),
                    ),
                )
            },
        ),

        // ==================== MÜQAVİLƏLƏR (6) ====================
        DocTemplate(
            id = "az_emek_muqavilesi",
            title = "Əmək müqaviləsi (Maddə 43)",
            subtitle = "FİN, ŞV, VÖEN, maaş, iş rejimi və sosial sığorta",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            isPro = true,
            placeholders = listOf("İşəgötürən və VÖEN", "İşçi (Ad, soyad, ata adı)", "FİN / ŞV / SSN", "Vəzifə", "Aylıq əmək haqqı", "Müddət"),
            docxBuilder = { f ->
                val employer = blank(f["İşəgötürən və VÖEN"], "«____________» MMC (VÖEN: ____________)")
                val employee = blank(f["İşçi (Ad, soyad, ata adı)"], "______________________________")
                val idData = blank(f["FİN / ŞV / SSN"], "AA № ________, FİN: _______, SSN: ____________")
                val role = blank(f["Vəzifə"], "________________")
                val salary = blank(f["Aylıq əmək haqqı"], "_______ AZN")
                val term = blank(f["Müddət"], "müddətsiz")
                DocxContent(
                    listOf(
                        DocParagraph(text = "ƏMƏK MÜQAVİLƏSİ  № ______", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "(AR Əmək Məcəlləsinin 43-cü maddəsinə uyğun)", isItalic = true, alignment = ParagraphAlignment.CENTER, fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = "Bakı şəhəri                                                    \"___\" ____________ 202__-ci il", fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "1. TƏRƏFLƏR", headingLevel = 2, fontFamily = "Serif"),
                        DocParagraph(text = "İşəgötürən: $employer, hüquqi ünvan: __________________________.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "İşçi: $employee ($idData), yaşayış ünvanı: __________________________.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "2. İŞ YERİ, VƏZİFƏ VƏ MÜDDƏT", headingLevel = 2, fontFamily = "Serif"),
                        DocParagraph(text = "İşçi əsas iş yeri üzrə \"$role\" vəzifəsinə qəbul edilir. Müqavilənin müddəti: $term. İşə başlama tarixi: \"___\" ____________ 202__-ci il.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "3. İŞ VƏ İSTİRAHƏT VAXTI", headingLevel = 2, fontFamily = "Serif"),
                        DocParagraph(text = "Həftəlik iş norması 40 saatdan (5 günlük iş həftəsi, 09:00–18:00, nahar 13:00–14:00) artıq olmamaqla müəyyən edilir. İllik əsas əmək məzuniyyəti: 30 (otuz) təqvim günü.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "4. ƏMƏK HAQQI VƏ SOSİAL SIĞORTA", headingLevel = 2, fontFamily = "Serif"),
                        DocParagraph(text = "Aylıq vəzifə maaşı: $salary (qanunvericiliklə nəzərdə tutulan vergi və məcburi ödənişlər çıxılmadan). İşəgötürən işçini məcburi dövlət sosial sığortası, işsizlikdən sığorta və icbari tibbi sığorta ilə təmin edir.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "5. TƏRƏFLƏRİN İMZALARI", headingLevel = 2, fontFamily = "Serif"),
                        DocParagraph(text = "İşəgötürən: ___________________ M.Y.        İşçi: ___________________", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_xidmet_muqavilesi",
            title = "Mülki-hüquqi xidmət müqaviləsi",
            subtitle = "Mülki Məcəllə — Sifarişçi və İcraçı (VÖEN)",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            placeholders = listOf("Sifarişçi", "İcraçı (VÖEN)", "Xidmətin nəticəsi", "Məbləğ", "Son tarix"),
            docxBuilder = { f ->
                val client = blank(f["Sifarişçi"], "«____________» MMC (VÖEN: ____________)")
                val vendor = blank(f["İcraçı (VÖEN)"], "Fərdi sahibkar __________________ (VÖEN: ____________)")
                val scope = blank(f["Xidmətin nəticəsi"], "________________________________________")
                val fee = blank(f["Məbləğ"], "_______ AZN")
                val deadline = blank(f["Son tarix"], "\"___\" ____________ 202__-ci il")
                DocxContent(
                    listOf(
                        DocParagraph(text = "XİDMƏT GÖSTƏRİLMƏSİ HAQQINDA MÜQAVİLƏ", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "(AR Mülki Məcəlləsinə əsasən)", isItalic = true, alignment = ParagraphAlignment.CENTER, fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "1. Tərəflər: Bir tərəfdən $client (Sifarişçi), digər tərəfdən $vendor (İcraçı) bu müqaviləni bağlayırlar.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "2. Müqavilənin predmeti: İcraçı müəyyən edilmiş müddətədək aşağıdakı konkret xidməti nəticəni təhvil verir: $scope.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "3. Qeyd (Maddə 7 uyğunluğu): İcraçı Sifarişçinin daxili əmək intizamına və iş qrafikinə tabe deyildir, xidməti müstəqil şəkildə və öz vasitələri ilə yerinə yetirir.", isItalic = true, alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 11),
                        DocParagraph(text = "4. Xidmət haqqı və təhvil: Ümumi məbləğ $fee təşkil edir. Ödəniş Təhvil-Təslim Aktı imzalandıqdan sonra 5 bank günü ərzində köçürülür. İcra müddəti: $deadline.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Sifarişçi: ___________________ M.Y.        İcraçı: ___________________ M.Y.", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_icare_muqavilesi",
            title = "Mənzil / ofis icarə müqaviləsi",
            subtitle = "Aylıq icarə, depozit və kommunal öhdəliklər",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            placeholders = listOf("İcarəyə verən", "İcarəçi", "Ünvan və sahə", "Aylıq haqq", "Depozit", "Müddət"),
            docxBuilder = { f ->
                val owner = blank(f["İcarəyə verən"], "______________________________")
                val tenant = blank(f["İcarəçi"], "______________________________")
                val addr = blank(f["Ünvan və sahə"], "Bakı ş., ____________, sahəsi ___ kv.m")
                val rent = blank(f["Aylıq haqq"], "_____ AZN")
                val deposit = blank(f["Depozit"], "_____ AZN")
                val term = blank(f["Müddət"], "12 (on iki) ay")
                DocxContent(
                    listOf(
                        DocParagraph(text = "İCARƏ MÜQAVİLƏSİ  № ______", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = "Bakı şəhəri                                                    \"___\" ____________ 202__-ci il", fontSizeSp = 11, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "1. Tərəflər: $owner (İcarəyə verən) və $tenant (İcarəçi).", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "2. Obyekt: $addr ünvanında yerləşən daşınmaz əmlak $term müddətinə icarəyə verilir.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "3. İcarə haqqı: Hər ayın 5-dək $rent məbləğində ödənilir. Təminat depoziti: $deposit (müqavilə bitdikdə əmlak zədəsiz qaytarılarsa geri ödənilir).", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "4. Kommunal xərclər (elektrik, su, qaz, internet) İcarəçi tərəfindən ödənilir.", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "İcarəyə verən: ___________________        İcarəçi: ___________________", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_alqi_satqi",
            title = "Alqı-satqı müqaviləsi",
            subtitle = "Əşya, texnika və ya avadanlıq satışı üçün blank",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            placeholders = listOf("Satıcı", "Alıcı", "Məhsul təsviri", "Qiymət"),
            docxBuilder = { f ->
                val seller = blank(f["Satıcı"], "______________________________")
                val buyer = blank(f["Alıcı"], "______________________________")
                val item = blank(f["Məhsul təsviri"], "______________________________")
                val price = blank(f["Qiymət"], "_______ AZN")
                DocxContent(
                    listOf(
                        DocParagraph(text = "ALQI-SATQI MÜQAVİLƏSİ", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Satıcı: $seller        |        Alıcı: $buyer", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "1. Satıcı \"$item\" əşyasını $price məbləğində Alıcıya təhvil verir.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "2. Satıcı təsdiq edir ki, əşya üçüncü şəxslərin girovunda və ya mübahisə predmeti deyildir.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Satıcı: ___________________             Alıcı: ___________________", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_nda",
            title = "Məxfilik sazişi (NDA)",
            subtitle = "Kommersiya sirrinin qorunması haqqında saziş",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            isPro = true,
            placeholders = listOf("Açıqlayan tərəf", "Qəbul edən tərəf", "Müddət (il)"),
            docxBuilder = { f ->
                val p1 = blank(f["Açıqlayan tərəf"], "«____________» MMC")
                val p2 = blank(f["Qəbul edən tərəf"], "______________________________")
                val yrs = blank(f["Müddət (il)"], "3 (üç) il")
                DocxContent(
                    listOf(
                        DocParagraph(text = "MƏXFİLİLİK VƏ KOMMERSİYA SİRRİ SAZİŞİ (NDA)", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "1. $p1 tərəfindən $p2 tərəfinə təqdim olunan bütün maliyyə, texniki, müştəri bazası və kommersiya məlumatları məxfi sayılır.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "2. Qəbul edən tərəf yazılı razılıq olmadan bu məlumatları üçüncü şəxslərə açıqlamamalı və yalnız razılaşdırılmış məqsədlə istifadə etməlidir.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "3. Məxfilik öhdəliyi bu saziş imzalandıqdan sonra $yrs müddətində qüvvədə qalır.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tərəf 1: ___________________             Tərəf 2: ___________________", isBold = true, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_borc_qebzi",
            title = "Borc sənədi (qəbz)",
            subtitle = "ŞV məlumatları, məbləğ və qaytarma tarixi ilə",
            category = TemplateCategory.CONTRACTS,
            format = DocFormat.DOCX,
            placeholders = listOf("Borc verən", "Borc alan", "Məbləğ", "Qaytarma tarixi"),
            docxBuilder = { f ->
                val lender = blank(f["Borc verən"], "______________________________")
                val borrower = blank(f["Borc alan"], "______________________________")
                val amount = blank(f["Məbləğ"], "_______ AZN")
                val due = blank(f["Qaytarma tarixi"], "\"___\" ____________ 202__-ci il")
                DocxContent(
                    listOf(
                        DocParagraph(text = "BORC QƏBZİ", headingLevel = 1, alignment = ParagraphAlignment.CENTER, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "    Mən, $borrower (ŞV: AA № ________, FİN: _______), vətəndaş $lender şəxsindən $amount məbləğində pulu nağd / köçürmə yolu ilə tam qəbul etdim.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "    Həmin məbləği $due tarixinədək tam geri qaytarmağı öhdəmə götürürəm.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Tarix: \"___\" ____________ 202__-ci il", fontFamily = "Serif", fontSizeSp = 12),
                        DocParagraph(text = "Borc alanın imzası: ___________________", isBold = true, alignment = ParagraphAlignment.RIGHT, fontFamily = "Serif", fontSizeSp = 12),
                    ),
                )
            },
        ),

        // ==================== MALİYYƏ — XLSX (6) ====================
        DocTemplate(
            id = "az_faktura",
            title = "Hesab-faktura (ƏDV 18%)",
            subtitle = "Avtomatik cəm və 18% ƏDV formulaları ilə",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Hesab-Faktura",
                    headerColorHex = "1FA34F",
                    currencySuffix = "₼",
                    rows = listOf(
                        listOf("Xidmət / Məhsul", "Miqdar", "Vahid qiymət", "Məbləğ"),
                        listOf("Veb platforma hazırlanması", "1", "2500", "=B2*C2"),
                        listOf("Texniki dəstək (aylıq)", "3", "450", "=B3*C3"),
                        listOf("Server və təhlükəsizlik", "1", "350", "=B4*C4"),
                        listOf("Cəmi (ƏDV-siz)", "", "", "=SUM(D2:D4)"),
                        listOf("ƏDV (18%)", "", "", "=ROUND(D5*0.18,2)"),
                        listOf("YEKUN ÖDƏNİLƏCƏK", "", "", "=D5+D6"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_maas_cedveli",
            title = "Əmək haqqı cədvəli (DSMF/İTS)",
            subtitle = "Gross, DSMF, İTS və təmiz əmək haqqı hesablaması",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            isPro = true,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Maaş Cədvəli",
                    headerColorHex = "116A32",
                    currencySuffix = "₼",
                    rows = listOf(
                        listOf("Əməkdaş", "Vəzifə", "Gross", "DSMF+İTS (təqribi)", "Təmiz (Net)"),
                        listOf("Əliyev Kamran", "Layihə rəhbəri", "2400", "=ROUND(C2*0.11,2)", "=C2-D2"),
                        listOf("Məmmədova Nigar", "Baş mühasib", "2100", "=ROUND(C3*0.11,2)", "=C3-D3"),
                        listOf("Həsənov Tural", "Proqramçı", "2800", "=ROUND(C4*0.11,2)", "=C4-D4"),
                        listOf("Quliyeva Leyla", "HR mütəxəssis", "1500", "=ROUND(C5*0.10,2)", "=C5-D5"),
                        listOf("CƏMİ", "", "=SUM(C2:C5)", "=SUM(D2:D5)", "=SUM(E2:E5)"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_ayliq_budce",
            title = "Aylıq büdcə planı",
            subtitle = "Plan, faktiki xərc və fərq hesablaması",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Büdcə",
                    headerColorHex = "2563EB",
                    currencySuffix = "₼",
                    rows = listOf(
                        listOf("Xərc kateqoriyası", "Plan", "Faktiki", "Fərq"),
                        listOf("Ofis icarəsi", "1200", "1200", "=B2-C2"),
                        listOf("Kommunal və internet", "250", "215", "=B3-C3"),
                        listOf("Reklam və marketinq", "800", "940", "=B4-C4"),
                        listOf("Nəqliyyat / logistika", "350", "290", "=B5-C5"),
                        listOf("CƏMİ", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_anbar_qaligi",
            title = "Anbar qalığı və dəyəri",
            subtitle = "Giriş, çıxış, qalıq və ümumi dəyər cədvəli",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Anbar",
                    headerColorHex = "0F766E",
                    rows = listOf(
                        listOf("Məhsul", "Giriş", "Çıxış", "Qalıq", "Dəyər (AZN)"),
                        listOf("A4 kağız (qutu)", "120", "74", "=B2-C2", "=D2*9"),
                        listOf("Toner kartric", "25", "11", "=B3-C3", "=D3*65"),
                        listOf("Qovluq-register", "200", "130", "=B4-C4", "=D4*4"),
                        listOf("CƏMİ", "=SUM(B2:B4)", "=SUM(C2:C4)", "=SUM(D2:D4)", "=SUM(E2:E4)"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_satis_hesabati",
            title = "Satış hesabatı (Kvartal)",
            subtitle = "Qrafikə hazır aylıq satış göstəriciləri",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Satış",
                    headerColorHex = "1FA34F",
                    currencySuffix = "₼",
                    rows = listOf(
                        listOf("Ay", "Satış", "Xərc", "Xalis mənfəət"),
                        listOf("Yanvar", "18500", "11200", "=B2-C2"),
                        listOf("Fevral", "21400", "12400", "=B3-C3"),
                        listOf("Mart", "25800", "13900", "=B4-C4"),
                        listOf("Aprel", "23900", "13100", "=B5-C5"),
                        listOf("CƏMİ", "=SUM(B2:B5)", "=SUM(C2:C5)", "=SUM(D2:D5)"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_kassa_kitabi",
            title = "Kassa kitabı (Mədaxil/Məxaric)",
            subtitle = "Gündəlik nağd pul axını və qalıq izləməsi",
            category = TemplateCategory.FINANCE,
            format = DocFormat.XLSX,
            sheetBuilder = {
                SpreadsheetData(
                    sheetName = "Kassa",
                    headerColorHex = "E05334",
                    currencySuffix = "₼",
                    rows = listOf(
                        listOf("Əməliyyat", "Mədaxil", "Məxaric", "Balans"),
                        listOf("İlkin qalıq", "5000", "0", "=B2-C2"),
                        listOf("Müştəri ödənişi #104", "1850", "0", "=D2+B3-C3"),
                        listOf("Ofis ləvazimatı", "0", "320", "=D3+B4-C4"),
                        listOf("CƏMİ", "=SUM(B2:B4)", "=SUM(C2:C4)", "=B2+B3+B4-C2-C3-C4"),
                    ),
                )
            },
        ),

        // ==================== CV & TƏQDİMATLAR (4) ====================
        DocTemplate(
            id = "az_cv",
            title = "Peşəkar CV (Müasir)",
            subtitle = "Azərbaycan əmək bazarına uyğun ATS formatlı CV",
            category = TemplateCategory.CAREER,
            format = DocFormat.DOCX,
            placeholders = listOf("Ad, soyad", "Vəzifə", "Telefon və e-poçt", "İş təcrübəsi", "Təhsil", "Bacarıqlar"),
            docxBuilder = { f ->
                val name = blank(f["Ad, soyad"], "AD SOYAD")
                val role = blank(f["Vəzifə"], "Baş Mütəxəssis / Proqramçı")
                val contact = blank(f["Telefon və e-poçt"], "Bakı, Azərbaycan  •  +994 __ ___ __ __  •  email@example.az")
                val exp = blank(f["İş təcrübəsi"], "Şirkət adı — Vəzifə (2023–2026): Əsas nailiyyətlər və məsuliyyətlər.")
                val edu = blank(f["Təhsil"], "Universitet adı — İxtisas, Bakalavr (2019–2023)")
                val skills = blank(f["Bacarıqlar"], "MS Office, Layihə idarəetməsi, Azərbaycan (Ana dili), İngilis (B2)")
                DocxContent(
                    listOf(
                        DocParagraph(text = name.uppercase(), headingLevel = 1, textColorHex = "14532D"),
                        DocParagraph(text = role, isBold = true, fontSizeSp = 14, textColorHex = "16A34A"),
                        DocParagraph(text = contact, fontSizeSp = 11, textColorHex = "475569"),
                        DocParagraph(text = "──────────────────────────────────────────────", textColorHex = "CBD5E1"),
                        DocParagraph(text = "QISA XÜLASƏ", headingLevel = 2, textColorHex = "0F172A"),
                        DocParagraph(text = "Nəticə yönümlü, komanda ilə işləmə bacarığı yüksək peşəkar. Strateji tapşırıqların vaxtında və keyfiyyətlə icrasında təcrübəli.", alignment = ParagraphAlignment.JUSTIFY),
                        DocParagraph(text = "İŞ TƏCRÜBƏSİ", headingLevel = 2, textColorHex = "0F172A"),
                        DocParagraph(text = exp, isBullet = true),
                        DocParagraph(text = "TƏHSİL", headingLevel = 2, textColorHex = "0F172A"),
                        DocParagraph(text = edu, isBullet = true),
                        DocParagraph(text = "BACARIQLAR VƏ DİLLƏR", headingLevel = 2, textColorHex = "0F172A"),
                        DocParagraph(text = skills),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_motivasiya",
            title = "Motivasiya məktubu",
            subtitle = "İş və ya təqaüd müraciəti üçün qısa və təsirli mətn",
            category = TemplateCategory.CAREER,
            format = DocFormat.DOCX,
            placeholders = listOf("Ad, soyad", "Vakansiya", "Şirkət", "Niyə siz?"),
            docxBuilder = { f ->
                val name = blank(f["Ad, soyad"], "________________")
                val role = blank(f["Vakansiya"], "________________")
                val company = blank(f["Şirkət"], "«____________» MMC")
                val why = blank(f["Niyə siz?"], "müvafiq sahədə praktiki təcrübəm və yeni texnologiyaları sürətlə mənimsəmək bacarığım")
                DocxContent(
                    listOf(
                        DocParagraph(text = "Hörmətli $company komandası,", isBold = true, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "    Elan etdiyiniz \"$role\" vakansiyası ilə böyük maraqla tanış oldum. Düşünürəm ki, $why bu vəzifə üzrə qarşıya qoyulmuş hədəflərə çatmağa mühüm töhfə verəcəkdir.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "    Müsahibə zamanı təcrübəmi və ideyalarımı ətraflı bölüşməkdən məmnun olaram.", alignment = ParagraphAlignment.JUSTIFY, fontFamily = "Serif"),
                        DocParagraph(text = ""),
                        DocParagraph(text = "Hörmətlə,\n$name", isBold = true, fontFamily = "Serif"),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_pitch_deck",
            title = "Startap Pitch Deck",
            subtitle = "İnvestor təqdimatı üçün 4 müasir slayd",
            category = TemplateCategory.CAREER,
            format = DocFormat.PPTX,
            pptxBuilder = {
                PptxContent(
                    listOf(
                        SlideItem(
                            title = "Problem və Fürsət",
                            body = "Kiçik bizneslərin 70%-i sənədləri hələ də əl ilə hazırlayır.\n\nMobil ofis həllinə tələbat ildə 35% artır.",
                            palette = SlidePalette.EMERALD,
                            layout = SlideLayout.STANDARD,
                            notes = "İlk 30 saniyədə bazardakı real problemi vurğulayın.",
                        ),
                        SlideItem(
                            title = "Həllimiz: QuadDoc",
                            body = "Yerli rəsmi blanklar\nSürətli mobil redaktə\n100% oflayn təhlükəsizlik",
                            palette = SlidePalette.SLATE,
                            layout = SlideLayout.PROCESS_STEPS,
                        ),
                        SlideItem(
                            title = "Bazar Göstəriciləri",
                            body = "250K+\nPotensial istifadəçi\n\n29+\nRəsmi AZ blank\n\n0 ms\nOflayn açılış",
                            palette = SlidePalette.EMERALD,
                            layout = SlideLayout.STAT_CARDS,
                        ),
                        SlideItem(
                            title = "İnvestisiya və Plan",
                            body = "Q1–Q2\n• Android & iOS beta\n• Korporativ blank paketi",
                            secondaryBody = "Q3–Q4\n• Bulud sinxronizasiya\n• B2B lisenziya modeli",
                            palette = SlidePalette.SAPPHIRE,
                            layout = SlideLayout.TWO_COLUMN,
                        ),
                    ),
                )
            },
        ),
        DocTemplate(
            id = "az_rubluk_hesabat",
            title = "Rüblük biznes hesabatı",
            subtitle = "Rəhbərlik üçün nəticə və KPI təqdimatı",
            category = TemplateCategory.CAREER,
            format = DocFormat.PPTX,
            pptxBuilder = {
                PptxContent(
                    listOf(
                        SlideItem(
                            title = "Rüblük İcmal — Q4 2026",
                            body = "Əsas maliyyə nəticələri, komanda KPI-ları və gələn rübün prioritetləri.",
                            palette = SlidePalette.SLATE,
                            layout = SlideLayout.STANDARD,
                        ),
                        SlideItem(
                            title = "Əsas Nailiyyətlər",
                            body = "Satış həcmi +24% artdı\nXidmət keyfiyyəti 96%-ə çatdı\nYeni tərəfdaşlar: 14 şirkət",
                            palette = SlidePalette.EMERALD,
                            layout = SlideLayout.STAT_CARDS,
                        ),
                        SlideItem(
                            title = "Növbəti Addımlar",
                            body = "Əməliyyat\n• Avtomatlaşdırma\n• Anbar optimallaşdırılması",
                            secondaryBody = "Böyümə\n• Regional genişlənmə\n• Rəqəmsal marketinq",
                            palette = SlidePalette.SAPPHIRE,
                            layout = SlideLayout.TWO_COLUMN,
                        ),
                    ),
                )
            },
        ),
    )

    fun byCategory(category: TemplateCategory): List<DocTemplate> =
        if (category == TemplateCategory.ALL) all else all.filter { it.category == category }
}
