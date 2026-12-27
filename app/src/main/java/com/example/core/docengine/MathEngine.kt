package com.example.core.docengine

import com.example.core.model.xmlEscape
import org.xmlpull.v1.XmlPullParser

/**
 * Pure-Kotlin Office MathML (OMML) AST, XML parser/serializer, and quick human-readable formula
 * builder supporting matrices, determinants, fractions, radicals, superscripts/subscripts,
 * n-ary integrals/sums/products, delimiters, accents, and full Unicode math symbols.
 */
sealed class MathNode {
    data class Text(val value: String) : MathNode()
    data class Seq(val items: List<MathNode>) : MathNode()
    data class Matrix(
        val rows: List<List<MathNode>>,
        val openDelim: String = "[",
        val closeDelim: String = "]",
    ) : MathNode()
    data class Fraction(val numerator: MathNode, val denominator: MathNode) : MathNode()
    data class Radical(val radicand: MathNode, val degree: MathNode? = null) : MathNode()
    data class Super(val base: MathNode, val exponent: MathNode) : MathNode()
    data class Sub(val base: MathNode, val subscript: MathNode) : MathNode()
    data class SubSuper(val base: MathNode, val subscript: MathNode, val exponent: MathNode) : MathNode()
    data class Nary(
        val operator: String,
        val lower: MathNode? = null,
        val upper: MathNode? = null,
        val body: MathNode = Text(""),
    ) : MathNode()
    data class Delimited(val open: String, val close: String, val body: MathNode) : MathNode()
    data class Accent(val base: MathNode, val accentChar: String = "⃗") : MathNode()

    fun toReadableText(): String = when (this) {
        is Text -> value
        is Seq -> items.joinToString("") { it.toReadableText() }
        is Matrix -> {
            val inner = rows.joinToString("; ") { row -> row.joinToString(", ") { it.toReadableText() } }
            "$openDelim$inner$closeDelim"
        }
        is Fraction -> "(${numerator.toReadableText()})/(${denominator.toReadableText()})"
        is Radical -> {
            val deg = degree?.toReadableText()?.trim().orEmpty()
            if (deg.isNotEmpty()) "${deg}√(${radicand.toReadableText()})" else "√(${radicand.toReadableText()})"
        }
        is Super -> "${base.toReadableText()}^${exponent.toReadableText()}"
        is Sub -> "${base.toReadableText()}_${subscript.toReadableText()}"
        is SubSuper -> "${base.toReadableText()}_${subscript.toReadableText()}^${exponent.toReadableText()}"
        is Nary -> {
            val lo = lower?.toReadableText()?.let { "_$it" }.orEmpty()
            val hi = upper?.toReadableText()?.let { "^$it" }.orEmpty()
            "$operator$lo$hi ${body.toReadableText()}".trim()
        }
        is Delimited -> "$open${body.toReadableText()}$close"
        is Accent -> "${base.toReadableText()}$accentChar"
    }

    /**
     * Converts AST into valid Office MathML XML so saved .docx files reopen accurately
     * in Microsoft Word, Google Docs, LibreOffice, and QuadDoc itself.
     */
    fun toOmmlXml(): String = when (this) {
        is Text -> if (value.isEmpty()) "" else "<m:r><m:t xml:space=\"preserve\">${xmlEscape(value)}</m:t></m:r>"
        is Seq -> items.joinToString("") { it.toOmmlXml() }
        is Matrix -> {
            val bodyRows = rows.joinToString("") { row ->
                "<m:mr>" + row.joinToString("") { cell -> "<m:e>${cell.toOmmlXml()}</m:e>" } + "</m:mr>"
            }
            val matXml = "<m:m>$bodyRows</m:m>"
            if (openDelim.isEmpty() && closeDelim.isEmpty()) {
                matXml
            } else {
                "<m:d><m:dPr><m:begChr m:val=\"${xmlEscape(openDelim)}\"/><m:endChr m:val=\"${xmlEscape(closeDelim)}\"/></m:dPr><m:e>$matXml</m:e></m:d>"
            }
        }
        is Fraction -> "<m:f><m:num>${numerator.toOmmlXml()}</m:num><m:den>${denominator.toOmmlXml()}</m:den></m:f>"
        is Radical -> {
            val degXml = degree?.toOmmlXml().orEmpty()
            val pr = if (degXml.isEmpty()) "<m:radPr><m:degHide m:val=\"1\"/></m:radPr>" else ""
            "<m:rad>$pr<m:deg>$degXml</m:deg><m:e>${radicand.toOmmlXml()}</m:e></m:rad>"
        }
        is Super -> "<m:sSup><m:e>${base.toOmmlXml()}</m:e><m:sup>${exponent.toOmmlXml()}</m:sup></m:sSup>"
        is Sub -> "<m:sSub><m:e>${base.toOmmlXml()}</m:e><m:sub>${subscript.toOmmlXml()}</m:sub></m:sSub>"
        is SubSuper -> "<m:sSubSup><m:e>${base.toOmmlXml()}</m:e><m:sub>${subscript.toOmmlXml()}</m:sub><m:sup>${exponent.toOmmlXml()}</m:sup></m:sSubSup>"
        is Nary -> {
            val lo = lower?.toOmmlXml().orEmpty()
            val hi = upper?.toOmmlXml().orEmpty()
            "<m:nary><m:naryPr><m:chr m:val=\"${xmlEscape(operator)}\"/></m:naryPr><m:sub>$lo</m:sub><m:sup>$hi</m:sup><m:e>${body.toOmmlXml()}</m:e></m:nary>"
        }
        is Delimited -> "<m:d><m:dPr><m:begChr m:val=\"${xmlEscape(open)}\"/><m:endChr m:val=\"${xmlEscape(close)}\"/></m:dPr><m:e>${body.toOmmlXml()}</m:e></m:d>"
        is Accent -> "<m:acc><m:accPr><m:chr m:val=\"${xmlEscape(accentChar)}\"/></m:accPr><m:e>${base.toOmmlXml()}</m:e></m:acc>"
    }

    /**
     * Compact editable matrix accessor for UI grid editors.
     */
    fun toSimpleMatrixOrNull(): SimpleMatrixData? {
        return when (this) {
            is Matrix -> SimpleMatrixData(
                rows = rows.map { row -> row.map { it.toReadableText() } },
                openDelim = openDelim,
                closeDelim = closeDelim,
            )
            is Delimited -> {
                val inner = (body as? Matrix) ?: (body as? Seq)?.items?.filterIsInstance<Matrix>()?.firstOrNull()
                inner?.let {
                    SimpleMatrixData(
                        rows = it.rows.map { r -> r.map { c -> c.toReadableText() } },
                        openDelim = open.ifEmpty { it.openDelim },
                        closeDelim = close.ifEmpty { it.closeDelim },
                    )
                }
            }
            else -> null
        }
    }
}

data class SimpleMatrixData(
    val rows: List<List<String>>,
    val openDelim: String = "[",
    val closeDelim: String = "]",
) {
    fun toMathNode(): MathNode.Matrix = MathNode.Matrix(
        rows = rows.map { row -> row.map { cell -> MathNode.Text(cell) } },
        openDelim = openDelim,
        closeDelim = closeDelim,
    )
}

/**
 * Recursive descent parser reading OMML tags straight from an XmlPullParser positioned
 * on the opening `<m:oMath>` or `<m:oMathPara>` START_TAG.
 */
object OmmlParser {

    fun parseCurrentOmml(parser: XmlPullParser): MathNode {
        val rootLocal = localName(parser.name)
        val items = parseContainer(parser, rootLocal)
        return simplify(items)
    }

    private fun localName(raw: String?): String = raw?.substringAfter(':').orEmpty()

    private fun attr(parser: XmlPullParser, localKey: String): String? {
        for (i in 0 until parser.attributeCount) {
            if (localName(parser.getAttributeName(i)) == localKey) {
                return parser.getAttributeValue(i)
            }
        }
        return null
    }

    private fun simplify(items: List<MathNode>): MathNode = when {
        items.isEmpty() -> MathNode.Text("")
        items.size == 1 -> items[0]
        else -> {
            // Unwrap Delimited wrapping a single Matrix directly into Matrix(open, close)
            MathNode.Seq(items)
        }
    }

    private fun parseContainer(parser: XmlPullParser, endTagLocal: String): List<MathNode> {
        val out = mutableListOf<MathNode>()
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "t" -> {
                        val txt = readTextUntilEnd(parser, "t")
                        if (txt.isNotEmpty()) out.add(MathNode.Text(txt))
                    }
                    "r" -> out.addAll(parseContainer(parser, "r"))
                    "oMath", "oMathPara", "e" -> {
                        val nested = parseContainer(parser, tag)
                        if (nested.isNotEmpty()) out.add(simplify(nested))
                    }
                    "f" -> out.add(parseFraction(parser))
                    "rad" -> out.add(parseRadical(parser))
                    "sSup" -> out.add(parseSuper(parser))
                    "sSub" -> out.add(parseSub(parser))
                    "sSubSup" -> out.add(parseSubSuper(parser))
                    "nary" -> out.add(parseNary(parser))
                    "d" -> out.add(parseDelimited(parser))
                    "m" -> out.add(parseMatrix(parser))
                    "acc" -> out.add(parseAccent(parser))
                    "eqArr" -> out.add(parseEqArr(parser))
                    "rPr", "fPr", "radPr", "sSupPr", "sSubPr", "sSubSupPr",
                    "naryPr", "dPr", "mPr", "accPr", "ctrlPr", "argPr", "eqArrPr" -> skipElement(parser, tag)
                    else -> {
                        val child = parseContainer(parser, tag)
                        if (child.isNotEmpty()) out.addAll(child)
                    }
                }
                XmlPullParser.END_TAG -> if (tag == endTagLocal) return out
            }
            event = parser.next()
        }
        return out
    }

    private fun readTextUntilEnd(parser: XmlPullParser, endTagLocal: String): String {
        val sb = StringBuilder()
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.TEXT -> sb.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> if (localName(parser.name) == endTagLocal) return sb.toString()
            }
            event = parser.next()
        }
        return sb.toString()
    }

    private fun skipElement(parser: XmlPullParser, endTagLocal: String) {
        var depth = 1
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT && depth > 0) {
            if (event == XmlPullParser.START_TAG) depth++
            else if (event == XmlPullParser.END_TAG) {
                depth--
                if (depth == 0 && localName(parser.name) == endTagLocal) return
            }
            event = parser.next()
        }
    }

    private fun parseFraction(parser: XmlPullParser): MathNode.Fraction {
        var num: MathNode = MathNode.Text("")
        var den: MathNode = MathNode.Text("")
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "num" -> num = simplify(parseContainer(parser, "num"))
                    "den" -> den = simplify(parseContainer(parser, "den"))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "f") break
            }
            event = parser.next()
        }
        return MathNode.Fraction(num, den)
    }

    private fun parseRadical(parser: XmlPullParser): MathNode.Radical {
        var deg: MathNode? = null
        var rad: MathNode = MathNode.Text("")
        var hideDeg = false
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "radPr" -> {
                        var ev2 = parser.next()
                        while (ev2 != XmlPullParser.END_DOCUMENT) {
                            val t2 = localName(parser.name)
                            if (ev2 == XmlPullParser.START_TAG && t2 == "degHide") {
                                val v = attr(parser, "val")
                                hideDeg = v == null || v == "1" || v == "true"
                            } else if (ev2 == XmlPullParser.END_TAG && t2 == "radPr") break
                            ev2 = parser.next()
                        }
                    }
                    "deg" -> {
                        val parsed = simplify(parseContainer(parser, "deg"))
                        if (parsed.toReadableText().isNotBlank()) deg = parsed
                    }
                    "e" -> rad = simplify(parseContainer(parser, "e"))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "rad") break
            }
            event = parser.next()
        }
        return MathNode.Radical(rad, if (hideDeg) null else deg)
    }

    private fun parseSuper(parser: XmlPullParser): MathNode.Super {
        var base: MathNode = MathNode.Text("")
        var sup: MathNode = MathNode.Text("")
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "e" -> base = simplify(parseContainer(parser, "e"))
                    "sup" -> sup = simplify(parseContainer(parser, "sup"))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "sSup") break
            }
            event = parser.next()
        }
        return MathNode.Super(base, sup)
    }

    private fun parseSub(parser: XmlPullParser): MathNode.Sub {
        var base: MathNode = MathNode.Text("")
        var sub: MathNode = MathNode.Text("")
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "e" -> base = simplify(parseContainer(parser, "e"))
                    "sub" -> sub = simplify(parseContainer(parser, "sub"))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "sSub") break
            }
            event = parser.next()
        }
        return MathNode.Sub(base, sub)
    }

    private fun parseSubSuper(parser: XmlPullParser): MathNode.SubSuper {
        var base: MathNode = MathNode.Text("")
        var sub: MathNode = MathNode.Text("")
        var sup: MathNode = MathNode.Text("")
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "e" -> base = simplify(parseContainer(parser, "e"))
                    "sub" -> sub = simplify(parseContainer(parser, "sub"))
                    "sup" -> sup = simplify(parseContainer(parser, "sup"))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "sSubSup") break
            }
            event = parser.next()
        }
        return MathNode.SubSuper(base, sub, sup)
    }

    private fun parseNary(parser: XmlPullParser): MathNode.Nary {
        var op = "∫"
        var sub: MathNode? = null
        var sup: MathNode? = null
        var body: MathNode = MathNode.Text("")
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "naryPr" -> {
                        var ev2 = parser.next()
                        while (ev2 != XmlPullParser.END_DOCUMENT) {
                            val t2 = localName(parser.name)
                            if (ev2 == XmlPullParser.START_TAG && t2 == "chr") {
                                op = attr(parser, "val") ?: op
                            } else if (ev2 == XmlPullParser.END_TAG && t2 == "naryPr") break
                            ev2 = parser.next()
                        }
                    }
                    "sub" -> {
                        val n = simplify(parseContainer(parser, "sub"))
                        if (n.toReadableText().isNotBlank()) sub = n
                    }
                    "sup" -> {
                        val n = simplify(parseContainer(parser, "sup"))
                        if (n.toReadableText().isNotBlank()) sup = n
                    }
                    "e" -> body = simplify(parseContainer(parser, "e"))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "nary") break
            }
            event = parser.next()
        }
        return MathNode.Nary(op, sub, sup, body)
    }

    private fun parseDelimited(parser: XmlPullParser): MathNode {
        var open = "("
        var close = ")"
        val elements = mutableListOf<MathNode>()
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "dPr" -> {
                        var ev2 = parser.next()
                        while (ev2 != XmlPullParser.END_DOCUMENT) {
                            val t2 = localName(parser.name)
                            if (ev2 == XmlPullParser.START_TAG) {
                                when (t2) {
                                    "begChr" -> open = attr(parser, "val") ?: ""
                                    "endChr" -> close = attr(parser, "val") ?: ""
                                }
                            } else if (ev2 == XmlPullParser.END_TAG && t2 == "dPr") break
                            ev2 = parser.next()
                        }
                    }
                    "e" -> elements.add(simplify(parseContainer(parser, "e")))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "d") break
            }
            event = parser.next()
        }
        // Directly merge delimiters onto a single inner Matrix for clean vector brackets!
        if (elements.size == 1 && elements[0] is MathNode.Matrix) {
            return (elements[0] as MathNode.Matrix).copy(openDelim = open, closeDelim = close)
        }
        val body = if (elements.size == 1) elements[0] else MathNode.Seq(elements.flatMapIndexed { idx, node ->
            if (idx == 0) listOf(node) else listOf(MathNode.Text(", "), node)
        })
        return MathNode.Delimited(open, close, body)
    }

    private fun parseMatrix(parser: XmlPullParser): MathNode.Matrix {
        val rows = mutableListOf<List<MathNode>>()
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "mr" -> {
                        val row = mutableListOf<MathNode>()
                        var ev2 = parser.next()
                        while (ev2 != XmlPullParser.END_DOCUMENT) {
                            val t2 = localName(parser.name)
                            if (ev2 == XmlPullParser.START_TAG && t2 == "e") {
                                row.add(simplify(parseContainer(parser, "e")))
                            } else if (ev2 == XmlPullParser.END_TAG && t2 == "mr") break
                            ev2 = parser.next()
                        }
                        if (row.isNotEmpty()) rows.add(row)
                    }
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "m") break
            }
            event = parser.next()
        }
        return MathNode.Matrix(
            rows = if (rows.isEmpty()) listOf(listOf(MathNode.Text(""))) else rows,
            openDelim = "",
            closeDelim = "",
        )
    }

    private fun parseEqArr(parser: XmlPullParser): MathNode.Matrix {
        val rows = mutableListOf<List<MathNode>>()
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "e" -> rows.add(listOf(simplify(parseContainer(parser, "e"))))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "eqArr") break
            }
            event = parser.next()
        }
        return MathNode.Matrix(rows = rows.ifEmpty { listOf(listOf(MathNode.Text(""))) }, openDelim = "", closeDelim = "")
    }

    private fun parseAccent(parser: XmlPullParser): MathNode.Accent {
        var accent = "⃗"
        var base: MathNode = MathNode.Text("")
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = localName(parser.name)
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "accPr" -> {
                        var ev2 = parser.next()
                        while (ev2 != XmlPullParser.END_DOCUMENT) {
                            val t2 = localName(parser.name)
                            if (ev2 == XmlPullParser.START_TAG && t2 == "chr") {
                                accent = attr(parser, "val") ?: accent
                            } else if (ev2 == XmlPullParser.END_TAG && t2 == "accPr") break
                            ev2 = parser.next()
                        }
                    }
                    "e" -> base = simplify(parseContainer(parser, "e"))
                    else -> skipElement(parser, tag)
                }
                XmlPullParser.END_TAG -> if (tag == "acc") break
            }
            event = parser.next()
        }
        return MathNode.Accent(base, accent)
    }
}

/**
 * Friendly quick-formula syntax parser so users can create/edit rich math inside QuadDoc without XML:
 * - `matrix[1, 2; 3, 4]` or `pmatrix(1, 2; 3, 4)` or `det|a, b; c, d|`
 * - `frac(numerator, denominator)`
 * - `sqrt(expr)` or `root(n, expr)`
 * - `sum(lower, upper, body)` / `int(lower, upper, body)` / `prod(lower, upper, body)`
 * - Any text with `^` superscript or `_` subscript (e.g. `A^(-1)`, `x_1`)
 */
object QuickMathParser {
    private val matrixRegex = Regex("""^(pmatrix|bmatrix|vmatrix|det|matrix)\s*([\[(|\{])(.+)([\])|\}])$""", RegexOption.IGNORE_CASE)
    private val funcRegex = Regex("""^(frac|sqrt|root|sum|int|prod)\s*\((.+)\)$""", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): MathNode {
        val raw = rawInput.trim()
        if (raw.isEmpty()) return MathNode.Text("")

        // Compound equations separated by '='
        if (raw.contains('=') && !raw.startsWith("sum(", true) && !raw.startsWith("int(", true)) {
            val eqIdx = raw.indexOf('=')
            val left = raw.substring(0, eqIdx).trim()
            val right = raw.substring(eqIdx + 1).trim()
            if (left.isNotEmpty() && right.isNotEmpty() && !left.contains('[') && right.contains('[')) {
                return MathNode.Seq(listOf(parse(left), MathNode.Text(" = "), parse(right)))
            }
        }

        matrixRegex.matchEntire(raw)?.let { m ->
            val kind = m.groupValues[1].lowercase()
            val open = when (kind) {
                "pmatrix" -> "("
                "vmatrix", "det" -> "|"
                "bmatrix", "matrix" -> "["
                else -> m.groupValues[2]
            }
            val close = when (open) {
                "(" -> ")"
                "[" -> "]"
                "{" -> "}"
                "|" -> "|"
                else -> m.groupValues[4]
            }
            val rows = m.groupValues[3]
                .split(';')
                .map { rowStr ->
                    rowStr.split(',').map { cell -> parse(cell.trim()) }
                }
                .filter { it.isNotEmpty() }
            if (rows.isNotEmpty()) return MathNode.Matrix(rows, open, close)
        }

        funcRegex.matchEntire(raw)?.let { m ->
            val fn = m.groupValues[1].lowercase()
            val args = splitArgs(m.groupValues[2])
            return when (fn) {
                "frac" -> MathNode.Fraction(
                    parse(args.getOrElse(0) { "" }),
                    parse(args.getOrElse(1) { "" }),
                )
                "sqrt" -> MathNode.Radical(parse(args.getOrElse(0) { "" }))
                "root" -> MathNode.Radical(
                    radicand = parse(args.getOrElse(1) { "" }),
                    degree = parse(args.getOrElse(0) { "3" }),
                )
                "sum" -> MathNode.Nary(
                    operator = "∑",
                    lower = args.getOrNull(0)?.takeIf { it.isNotBlank() }?.let(::parse),
                    upper = args.getOrNull(1)?.takeIf { it.isNotBlank() }?.let(::parse),
                    body = parse(args.getOrElse(2) { "" }),
                )
                "int" -> MathNode.Nary(
                    operator = "∫",
                    lower = args.getOrNull(0)?.takeIf { it.isNotBlank() }?.let(::parse),
                    upper = args.getOrNull(1)?.takeIf { it.isNotBlank() }?.let(::parse),
                    body = parse(args.getOrElse(2) { "" }),
                )
                "prod" -> MathNode.Nary(
                    operator = "∏",
                    lower = args.getOrNull(0)?.takeIf { it.isNotBlank() }?.let(::parse),
                    upper = args.getOrNull(1)?.takeIf { it.isNotBlank() }?.let(::parse),
                    body = parse(args.getOrElse(2) { "" }),
                )
                else -> MathNode.Text(raw)
            }
        }

        // Inline superscript/subscript like x^2 or A_11
        val supIdx = raw.indexOf('^')
        if (supIdx > 0 && supIdx < raw.lastIndex) {
            val base = raw.substring(0, supIdx).trim()
            val exp = raw.substring(supIdx + 1).trim().removeSurrounding("(", ")")
            return MathNode.Super(MathNode.Text(base), MathNode.Text(exp))
        }
        val subIdx = raw.indexOf('_')
        if (subIdx > 0 && subIdx < raw.lastIndex) {
            val base = raw.substring(0, subIdx).trim()
            val sub = raw.substring(subIdx + 1).trim().removeSurrounding("(", ")")
            return MathNode.Sub(MathNode.Text(base), MathNode.Text(sub))
        }

        return MathNode.Text(raw)
    }

    private fun splitArgs(input: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var depth = 0
        for (ch in input) {
            when {
                ch == '(' || ch == '[' -> { depth++; sb.append(ch) }
                ch == ')' || ch == ']' -> { depth--; sb.append(ch) }
                ch == ',' && depth == 0 -> { out.add(sb.toString().trim()); sb.clear() }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) out.add(sb.toString().trim())
        return out
    }
}
