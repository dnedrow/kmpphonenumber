package net.momsplate.kmpphonenumber

/**
 * Marks declarations that exist only so the library's own modules can share code. They are not
 * part of the supported API and may change or disappear in any release.
 */
@RequiresOptIn(
    message = "This is internal to kmpphonenumber and may change without notice.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.CONSTRUCTOR)
public annotation class InternalPhoneNumberApi
