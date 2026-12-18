package com.zmszm.lightlauncher.util

import android.icu.text.Transliterator

private val hanToLatin: Transliterator? by lazy {
  try {
    Transliterator.getInstance("Han-Latin; Latin-ASCII")
  } catch (_: Exception) {
    null
  }
}

/** Index letter of an app label: A-Z for latin initials, '#' when the initial cannot be romanised. */
internal fun letterOf(label: String): Char {
  val first = label.trim().firstOrNull() ?: return '#'
  if (first in 'A'..'Z' || first in 'a'..'z') return first.uppercaseChar()
  val latin =
    try {
      hanToLatin?.transliterate(first.toString()).orEmpty()
    } catch (_: Exception) {
      ""
    }
  return latin.firstOrNull { it in 'a'..'z' || it in 'A'..'Z' }?.uppercaseChar() ?: '#'
}
