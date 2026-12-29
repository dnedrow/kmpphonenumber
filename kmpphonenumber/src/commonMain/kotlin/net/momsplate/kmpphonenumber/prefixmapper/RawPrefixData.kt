package net.momsplate.kmpphonenumber.prefixmapper

import net.momsplate.kmpphonenumber.InternalPhoneNumberApi

/** Encoded prefix-to-description data, as produced by the build-time generator. */
@InternalPhoneNumberApi
public interface RawPrefixData {
    /**
     * The languages available for each data key, encoded as `44=de,en;1201=en`. A key is a
     * country calling code, except in North America where it is `1` followed by the area code.
     */
    public val index: String

    /** The encoded prefix map for [key] in [language], or null if there is none. */
    public fun data(key: Int, language: String): String?
}
