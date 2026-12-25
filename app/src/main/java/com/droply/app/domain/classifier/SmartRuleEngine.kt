package com.droply.app.domain.classifier

import com.droply.app.domain.model.ContentType
import com.droply.app.domain.model.RuleConditionType
import com.droply.app.domain.model.SmartRule
import com.droply.app.domain.model.SourcePlatform

data class SmartRuleInput(
    val url: String? = null,
    val title: String? = null,
    val textContent: String? = null,
    val fileName: String? = null,
    val sourcePlatform: SourcePlatform,
    val contentType: ContentType
)

data class SmartRuleMatch(
    val collectionId: String,
    val matchedRuleId: String? = null,
    val autoTag: String? = null
)

/**
 * Evaluates local user-editable Smart Rules in priority order to determine the target collection.
 */
object SmartRuleEngine {

    fun evaluate(
        input: SmartRuleInput,
        rules: List<SmartRule>,
        fallbackCollectionId: String
    ): SmartRuleMatch {
        val activeRules = rules
            .filter { it.isEnabled && it.conditionValue.isNotBlank() }
            .sortedByDescending { it.priority }

        val host = input.url?.let { SourcePlatformDetector.extractHost(it) } ?: ""
        val extension = ContentTypeClassifier.extractExtension(input.fileName ?: input.url)
        val combinedText = buildString {
            if (!input.title.isNullOrBlank()) append(input.title).append(' ')
            if (!input.textContent.isNullOrBlank()) append(input.textContent).append(' ')
            if (!input.url.isNullOrBlank()) append(input.url)
        }.lowercase()

        for (rule in activeRules) {
            val value = rule.conditionValue.trim().lowercase()
            val matched = when (rule.conditionType) {
                RuleConditionType.DOMAIN_CONTAINS -> {
                    host.isNotEmpty() && host.contains(value)
                }
                RuleConditionType.EXTENSION_EQUALS -> {
                    val normalizedExt = value.removePrefix(".")
                    extension.isNotEmpty() && extension == normalizedExt
                }
                RuleConditionType.KEYWORD_CONTAINS -> {
                    combinedText.contains(value)
                }
                RuleConditionType.PLATFORM_EQUALS -> {
                    input.sourcePlatform.name.equals(value, ignoreCase = true)
                }
                RuleConditionType.CONTENT_TYPE_EQUALS -> {
                    input.contentType.name.equals(value, ignoreCase = true)
                }
            }
            if (matched) {
                return SmartRuleMatch(
                    collectionId = rule.targetCollectionId,
                    matchedRuleId = rule.id,
                    autoTag = rule.autoTag?.takeIf { it.isNotBlank() }
                )
            }
        }

        return SmartRuleMatch(collectionId = fallbackCollectionId)
    }
}
