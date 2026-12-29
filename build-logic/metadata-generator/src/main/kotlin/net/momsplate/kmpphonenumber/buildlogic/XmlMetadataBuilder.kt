package net.momsplate.kmpphonenumber.buildlogic

import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.File
import java.util.TreeSet
import javax.xml.parsers.DocumentBuilderFactory

/** Which upstream XML file is being read; the files share a schema but are processed differently. */
enum class MetadataKind { PHONE_NUMBER, SHORT_NUMBER, ALTERNATE_FORMATS }

/**
 * Builds metadata from upstream's XML files.
 *
 * This is a port of upstream's `BuildMetadataFromXml` tool (Apache License 2.0, The Libphonenumber
 * Authors) and deliberately follows its processing rules step for step, so the result matches the
 * metadata upstream ships in its own binaries.
 */
object XmlMetadataBuilder {

    fun build(xmlFile: File, kind: MetadataKind): List<GenMetadata> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlFile)
        document.documentElement.normalize()
        return document.documentElement.getElementsByTagName("territory").elements().map { territory ->
            loadCountryMetadata(territory.getAttribute("id"), territory, kind)
        }
    }

    /** Maps each country calling code to its regions, main region first. */
    fun countryCodeToRegionCodes(metadata: List<GenMetadata>): Map<Int, List<String>> {
        val result = sortedMapOf<Int, MutableList<String>>()
        for (entry in metadata) {
            val regions = result[entry.countryCode]
            when {
                regions == null ->
                    result[entry.countryCode] = if (entry.id.isEmpty()) mutableListOf() else mutableListOf(entry.id)
                entry.mainCountryForCode -> regions.add(0, entry.id)
                else -> regions.add(entry.id)
            }
        }
        return result
    }

    private fun validatePattern(regex: String, removeWhitespace: Boolean = false): String {
        val compressed = if (removeWhitespace) regex.replace(WHITESPACE, "") else regex
        require("|)" !in compressed) { "| should not be followed directly by ) in '$regex'" }
        return MetadataPattern.parse(compressed).canonical
    }

    private fun loadCountryMetadata(regionCode: String, element: Element, kind: MetadataKind): GenMetadata {
        val nationalPrefix = element.getAttribute("nationalPrefix")
        val metadata = loadTerritoryTagMetadata(regionCode, element, nationalPrefix)
        loadAvailableFormats(
            metadata, element, nationalPrefix,
            nationalPrefixFormattingRule(element, nationalPrefix),
            element.hasAttribute("nationalPrefixOptionalWhenFormatting"),
        )
        if (kind != MetadataKind.ALTERNATE_FORMATS) {
            setRelevantDescPatterns(metadata, element, kind == MetadataKind.SHORT_NUMBER)
        }
        return metadata
    }

    private fun loadTerritoryTagMetadata(regionCode: String, element: Element, nationalPrefix: String): GenMetadata {
        val metadata = GenMetadata()
        metadata.id = regionCode
        if (element.hasAttribute("countryCode")) metadata.countryCode = element.getAttribute("countryCode").toInt()
        if (element.hasAttribute("leadingDigits")) {
            metadata.leadingDigits = validatePattern(element.getAttribute("leadingDigits"))
        }
        if (element.hasAttribute("internationalPrefix")) {
            metadata.internationalPrefix = validatePattern(element.getAttribute("internationalPrefix"))
        }
        if (element.hasAttribute("preferredInternationalPrefix")) {
            metadata.preferredInternationalPrefix = element.getAttribute("preferredInternationalPrefix")
        }
        if (element.hasAttribute("nationalPrefixForParsing")) {
            metadata.nationalPrefixForParsing = validatePattern(element.getAttribute("nationalPrefixForParsing"), true)
            if (element.hasAttribute("nationalPrefixTransformRule")) {
                metadata.nationalPrefixTransformRule = element.getAttribute("nationalPrefixTransformRule")
            }
        }
        if (nationalPrefix.isNotEmpty()) {
            metadata.nationalPrefix = nationalPrefix
            if (metadata.nationalPrefixForParsing.isEmpty()) metadata.nationalPrefixForParsing = nationalPrefix
        }
        if (element.hasAttribute("preferredExtnPrefix")) {
            metadata.preferredExtnPrefix = element.getAttribute("preferredExtnPrefix")
        }
        metadata.mainCountryForCode = element.hasAttribute("mainCountryForCode")
        metadata.mobileNumberPortableRegion = element.hasAttribute("mobileNumberPortableRegion")
        return metadata
    }

    private fun loadAvailableFormats(
        metadata: GenMetadata,
        element: Element,
        nationalPrefix: String,
        nationalPrefixFormattingRule: String,
        nationalPrefixOptionalWhenFormatting: Boolean,
    ) {
        val carrierCodeFormattingRule =
            if (element.hasAttribute("carrierCodeFormattingRule")) carrierCodeFormattingRule(element, nationalPrefix) else ""
        var hasExplicitIntlFormatDefined = false
        for (formatElement in element.getElementsByTagName("numberFormat").elements()) {
            val format = GenFormat()
            if (formatElement.hasAttribute("nationalPrefixFormattingRule")) {
                format.nationalPrefixFormattingRule = nationalPrefixFormattingRule(formatElement, nationalPrefix)
            } else if (nationalPrefixFormattingRule.isNotEmpty()) {
                format.nationalPrefixFormattingRule = nationalPrefixFormattingRule
            }
            format.nationalPrefixOptionalWhenFormatting =
                if (formatElement.hasAttribute("nationalPrefixOptionalWhenFormatting")) {
                    formatElement.getAttribute("nationalPrefixOptionalWhenFormatting").toBoolean()
                } else {
                    nationalPrefixOptionalWhenFormatting
                }
            if (formatElement.hasAttribute("carrierCodeFormattingRule")) {
                format.domesticCarrierCodeFormattingRule = carrierCodeFormattingRule(formatElement, nationalPrefix)
            } else if (carrierCodeFormattingRule.isNotEmpty()) {
                format.domesticCarrierCodeFormattingRule = carrierCodeFormattingRule
            }
            loadNationalFormat(metadata, formatElement, format)
            metadata.numberFormats += format
            if (loadInternationalFormat(metadata, formatElement, format)) hasExplicitIntlFormatDefined = true
        }
        if (!hasExplicitIntlFormatDefined) metadata.intlNumberFormats.clear()
    }

    private fun loadNationalFormat(metadata: GenMetadata, formatElement: Element, format: GenFormat) {
        setLeadingDigitsPatterns(formatElement, format)
        format.pattern = validatePattern(formatElement.getAttribute("pattern"))
        val formats = formatElement.getElementsByTagName("format")
        require(formats.length == 1) {
            "Invalid number of format patterns (${formats.length}) for country: ${metadata.describe()}"
        }
        format.format = formats.item(0).firstChild.nodeValue
    }

    /** Returns true when the element defines an explicit international format. */
    private fun loadInternationalFormat(metadata: GenMetadata, formatElement: Element, nationalFormat: GenFormat): Boolean {
        val intlFormats = formatElement.getElementsByTagName("intlFormat")
        require(intlFormats.length <= 1) { "Invalid number of intlFormat patterns for country: ${metadata.describe()}" }
        val explicit = intlFormats.length == 1
        val intlFormat: GenFormat
        if (!explicit) {
            intlFormat = nationalFormat.copy()
        } else {
            intlFormat = GenFormat()
            intlFormat.pattern = validatePattern(formatElement.getAttribute("pattern"))
            setLeadingDigitsPatterns(formatElement, intlFormat)
            val value = intlFormats.item(0).firstChild.nodeValue
            if (value != "NA") intlFormat.format = value
        }
        if (intlFormat.format.isNotEmpty()) metadata.intlNumberFormats += intlFormat
        return explicit
    }

    private fun setLeadingDigitsPatterns(formatElement: Element, format: GenFormat) {
        for (leadingDigits in formatElement.getElementsByTagName("leadingDigits").elements()) {
            format.leadingDigitsPatterns += validatePattern(leadingDigits.firstChild.nodeValue, true)
        }
    }

    private fun nationalPrefixFormattingRule(element: Element, nationalPrefix: String): String =
        element.getAttribute("nationalPrefixFormattingRule")
            .replaceFirst("\$NP", nationalPrefix)
            .replaceFirst("\$FG", "\$1")

    private fun carrierCodeFormattingRule(element: Element, nationalPrefix: String): String =
        element.getAttribute("carrierCodeFormattingRule")
            .replaceFirst("\$FG", "\$1")
            .replaceFirst("\$NP", nationalPrefix)

    private fun setRelevantDescPatterns(metadata: GenMetadata, element: Element, isShortNumberMetadata: Boolean) {
        val generalDesc = processDesc(null, element, DescType.GENERAL_DESC)
        setPossibleLengthsGeneralDesc(generalDesc, metadata.id, element, isShortNumberMetadata)
        metadata.descs[DescType.GENERAL_DESC] = generalDesc
        val types = if (isShortNumberMetadata) SHORT_NUMBER_TYPES else PHONE_NUMBER_TYPES
        for (type in types) metadata.descs[type] = processDesc(generalDesc, element, type)
        if (!isShortNumberMetadata) {
            metadata.sameMobileAndFixedLinePattern =
                metadata.descs.getValue(DescType.MOBILE).nationalNumberPattern ==
                metadata.descs.getValue(DescType.FIXED_LINE).nationalNumberPattern
        }
    }

    private fun processDesc(parentDesc: GenDesc?, countryElement: Element, type: DescType): GenDesc {
        val elements = countryElement.getElementsByTagName(type.tag)
        val desc = GenDesc()
        if (elements.length == 0) {
            desc.possibleLengths += -1
            return desc
        }
        require(elements.length == 1) { "Multiple elements with type ${type.tag} found." }
        val element = elements.item(0) as Element
        if (parentDesc != null) {
            val lengths = TreeSet<Int>()
            val localOnlyLengths = TreeSet<Int>()
            populatePossibleLengthSets(listOf(element), lengths, localOnlyLengths)
            setPossibleLengths(lengths, localOnlyLengths, parentDesc, desc)
        }
        val validPattern = element.getElementsByTagName("nationalNumberPattern")
        if (validPattern.length > 0) {
            desc.nationalNumberPattern = validatePattern(validPattern.item(0).firstChild.nodeValue, true)
        }
        val exampleNumber = element.getElementsByTagName("exampleNumber")
        if (exampleNumber.length > 0) desc.exampleNumber = exampleNumber.item(0).firstChild.nodeValue
        return desc
    }

    private fun parsePossibleLengths(value: String): Set<Int> {
        require(value.isNotEmpty()) { "Empty possibleLength string found." }
        val lengths = TreeSet<Int>()
        for (part in value.split(",")) {
            require(part.isNotEmpty()) { "Leading, trailing or adjacent commas in possible length string $value" }
            if (part[0] == '[') {
                require(part.last() == ']') { "Missing end of range character in possible length string $value" }
                val minMax = part.substring(1, part.length - 1).split("-")
                require(minMax.size == 2) { "Ranges must have exactly one - character: missing for $value" }
                val min = minMax[0].toInt()
                val max = minMax[1].toInt()
                require(max - min >= 2) { "The first number in a range should be two or more digits lower than the second: $value" }
                for (length in min..max) require(lengths.add(length)) { "Duplicate length element found ($length) in $value" }
            } else {
                require(lengths.add(part.toInt())) { "Duplicate length element found ($part) in $value" }
            }
        }
        return lengths
    }

    private fun populatePossibleLengthSets(roots: List<Element>, lengths: TreeSet<Int>, localOnlyLengths: TreeSet<Int>) {
        for (root in roots) {
            for (element in root.getElementsByTagName("possibleLengths").elements()) {
                val national = parsePossibleLengths(element.getAttribute("national"))
                if (element.hasAttribute("localOnly")) {
                    val localOnly = parsePossibleLengths(element.getAttribute("localOnly"))
                    val intersection = national.intersect(localOnly)
                    require(intersection.isEmpty()) {
                        "Possible length(s) found specified as a normal and local-only length: $intersection"
                    }
                    localOnlyLengths += localOnly
                }
                lengths += national
            }
        }
    }

    private fun setPossibleLengthsGeneralDesc(
        generalDesc: GenDesc,
        metadataId: String,
        data: Element,
        isShortNumberMetadata: Boolean,
    ) {
        val lengths = TreeSet<Int>()
        val localOnlyLengths = TreeSet<Int>()
        val generalDescNodes = data.getElementsByTagName("generalDesc")
        if (generalDescNodes.length > 0) {
            populatePossibleLengthSets(listOf(generalDescNodes.item(0) as Element), lengths, localOnlyLengths)
            require(lengths.isEmpty() && localOnlyLengths.isEmpty()) {
                "Found possible lengths specified at general desc: this should be derived from child elements. " +
                    "Affected country: $metadataId"
            }
        }
        if (!isShortNumberMetadata) {
            // Every description contributes except the ones that do not correspond to a number type.
            val contributing = data.childNodes.elements().filter { it.tagName != DescType.NO_INTERNATIONAL_DIALLING.tag }
            populatePossibleLengthSets(contributing, lengths, localOnlyLengths)
        } else {
            val shortCodes = data.getElementsByTagName(DescType.SHORT_CODE.tag)
            if (shortCodes.length > 0) {
                populatePossibleLengthSets(listOf(shortCodes.item(0) as Element), lengths, localOnlyLengths)
            }
            require(localOnlyLengths.isEmpty()) { "Found local-only lengths in short-number metadata" }
        }
        setPossibleLengths(lengths, localOnlyLengths, null, generalDesc)
    }

    private fun setPossibleLengths(lengths: TreeSet<Int>, localOnlyLengths: TreeSet<Int>, parentDesc: GenDesc?, desc: GenDesc) {
        desc.possibleLengths.clear()
        desc.possibleLengthsLocalOnly.clear()
        if (parentDesc == null || lengths.toList() != parentDesc.possibleLengths) {
            for (length in lengths) {
                require(parentDesc == null || length in parentDesc.possibleLengths) {
                    "Out-of-range possible length found ($length), parent lengths ${parentDesc?.possibleLengths}."
                }
                desc.possibleLengths += length
            }
        }
        for (length in localOnlyLengths) {
            if (length in lengths) continue
            require(
                parentDesc == null || length in parentDesc.possibleLengthsLocalOnly || length in parentDesc.possibleLengths,
            ) { "Out-of-range local-only possible length found ($length), parent length ${parentDesc?.possibleLengthsLocalOnly}." }
            desc.possibleLengthsLocalOnly += length
        }
    }

    private fun GenMetadata.describe(): String = id.ifEmpty { countryCode.toString() }

    private fun NodeList.elements(): List<Element> = (0 until length).map { item(it) }.filterIsInstance<Element>()

    private val WHITESPACE = Regex("\\s")

    private val PHONE_NUMBER_TYPES = listOf(
        DescType.FIXED_LINE, DescType.MOBILE, DescType.SHARED_COST, DescType.VOIP, DescType.PERSONAL_NUMBER,
        DescType.PAGER, DescType.UAN, DescType.VOICEMAIL, DescType.NO_INTERNATIONAL_DIALLING, DescType.TOLL_FREE,
        DescType.PREMIUM_RATE,
    )

    private val SHORT_NUMBER_TYPES = listOf(
        DescType.STANDARD_RATE, DescType.SHORT_CODE, DescType.CARRIER_SPECIFIC, DescType.EMERGENCY, DescType.TOLL_FREE,
        DescType.PREMIUM_RATE, DescType.SMS_SERVICES,
    )
}
