/*
 * Ported to Kotlin from libphonenumber (https://github.com/google/libphonenumber).
 * Copyright (C) The Libphonenumber Authors. Licensed under the Apache License, Version 2.0.
 */

package net.nedron.kmpphonenumber.upstream

import net.nedron.kmpphonenumber.PhoneNumberUtil
import net.nedron.kmpphonenumber.internal.metadata.MetadataSource
import net.nedron.kmpphonenumber.internal.metadata.RawMetadata
import net.nedron.kmpphonenumber.testing.TestRawMetadata
import net.nedron.kmpphonenumber.testing.testMetadataSource

/**
 * What upstream's `TestMetadataTestCase` and `PhoneNumberUtilTest` set up for their tests. The
 * numbers the tests share are in `TestNumbers`.
 */
internal object UpstreamTestSupport {
    /** An instance of PhoneNumberUtil that uses test metadata. */
    val phoneUtil: PhoneNumberUtil = PhoneNumberUtil(testMetadataSource)

    /**
     * Knows the country calling codes of the test metadata but has no metadata for any of them,
     * which is what upstream sets up with a mocked metadata source.
     */
    val phoneNumberUtilWithMissingMetadata: PhoneNumberUtil = PhoneNumberUtil(
        MetadataSource(
            object : RawMetadata by TestRawMetadata {
                override val regionCodes: List<String> get() = emptyList()
                override val nonGeographicalCountryCodes: List<Int> get() = emptyList()
                override fun region(regionCode: String): String? = null
                override fun nonGeographical(countryCode: Int): String? = null
            },
        ),
    )
}
