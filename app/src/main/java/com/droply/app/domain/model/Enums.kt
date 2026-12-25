package com.droply.app.domain.model

enum class ViewMode {
    MASONRY,
    GRID,
    LIST;

    companion object {
        fun fromName(name: String?): ViewMode {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MASONRY
        }
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromName(name: String?): ThemeMode {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYSTEM
        }
    }
}

enum class RuleConditionType {
    DOMAIN_CONTAINS,
    EXTENSION_EQUALS,
    KEYWORD_CONTAINS,
    PLATFORM_EQUALS,
    CONTENT_TYPE_EQUALS;

    companion object {
        fun fromName(name: String?): RuleConditionType {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DOMAIN_CONTAINS
        }
    }
}
