package com.example.tudastar.platform

import java.security.SecureRandom
import java.text.Normalizer

private val secureRandom = SecureRandom()

actual fun secureRandomBytes(size: Int): ByteArray = ByteArray(size).also { secureRandom.nextBytes(it) }

actual fun stripDiacritic(ch: Char): Char =
    Normalizer.normalize(ch.toString(), Normalizer.Form.NFD).firstOrNull() ?: ch
