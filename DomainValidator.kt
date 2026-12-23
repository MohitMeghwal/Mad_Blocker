package com.madblocker.utils

import java.util.Locale

object DomainValidator {
    private val DOMAIN_REGEX = Regex(
        """^(?=.{1,253}$)(?!-)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}$"""
    )

    fun normalize(raw: String): String {
        return raw.trim()
            .lowercase(Locale.ROOT)
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore(":")
            .removePrefix("*.")
            .trimEnd('.')
    }

    fun isValid(raw: String): Boolean {
        val domain = normalize(raw)
        return domain.isNotEmpty() && DOMAIN_REGEX.matches(domain)
    }

    fun matchesDomainOrSubdomain(queryDomain: String, ruleDomain: String): Boolean {
        return queryDomain == ruleDomain || queryDomain.endsWith(".$ruleDomain")
    }
}
