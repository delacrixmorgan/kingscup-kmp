package com.delacrixmorgan.kingscup.data.preferences.model

enum class ThemePreference {
    System,
    Light,
    Dark;

    companion object {
        /** For anyone who never chose a theme. The page of the web version has the same one, see index.html. */
        val Default = Dark
    }
}