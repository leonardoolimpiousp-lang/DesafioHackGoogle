package com.example.vacinaai.domain.rag

import java.text.Normalizer
import java.util.Locale

/**
 * Normalização e tokenização em pt-BR para a busca lexical (BM25) e para o boost por vacina.
 * - minúsculas, sem acento, sem stopwords, radical leve;
 * - siglas (SCR, VFA, BCG…) são preservadas.
 */
object TextoNormalizer {
    val SIGLAS_CONHECIDAS: Set<String> = setOf(
        "scr", "scrv", "vfa", "bcg", "vip", "vop", "vopb", "vorh",
        "dtp", "dtpa", "dt", "hpv", "hpv4", "hib", "vnc", "vnc10",
        "vnc13", "vpp23", "meningo", "menacwy", "pni", "crie",
        "esavi", "eapv", "sus", "ubs", "hiv", "rnds", "si-pni",
    )

    private val STOPWORDS: Set<String> = (
        "a o as os um uma uns umas de da do das dos d em na no nas nos num numa por pelo pela pelos pelas " +
            "para pra pro com sem e ou que qual quais quanto quanta quantos quantas quando como onde se ao aos " +
            "eh ser sao era foi esta estao estou tem ter tenho temos ha meu minha meus minhas seu sua seus suas " +
            "ele ela eles elas eu voce voces nos isso isto esse essa esses essas este estes estas aquele aquela " +
            "mais menos muito muita muitos muitas ja nao sim pode posso podem podemos devo deve devem fazer faz " +
            "tambem so ainda entao porque por pq lhe lhes me te mim ti sobre ate apos"
        ).split(Regex("\\s+")).toSet()

    private val SUFIXOS = listOf(
        "acoes", "acao", "mente", "idades", "idade", "ivas", "ivos", "iva", "ivo",
        "oes", "ais", "eis", "ao", "ar", "er", "ir", "as", "os", "es", "a", "o", "e", "s",
    )

    private val DIACRITICOS = Regex("\\p{M}+")
    private val TEM_DIGITO = Regex("\\d")
    private val SO_DIGITOS = Regex("^\\d+$")
    private val SIGLA_MISTA = Regex("^[a-z]+[A-Z][A-Za-z]*$")
    private val SIGLA_DIGITO = Regex("^[A-Z]{2,}\\d+$")
    private val TOKEN_BRUTO = Regex("[\\p{L}\\p{N}]+(?:-[\\p{L}\\p{N}]+)*")
    private val PALAVRA_REGEX = Regex("[\\p{L}\\p{N}]+(?:[-'][\\p{L}\\p{N}]+)*")
    private val QUEBRA_FRASE = Regex("(?<=[.!?])\\s+|\\n+")

    fun normalizar(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(DIACRITICOS, "")
            .lowercase(Locale.ROOT)

    fun radical(palavra: String): String {
        if (TEM_DIGITO.containsMatchIn(palavra)) return palavra
        for (suf in SUFIXOS) {
            if (palavra.endsWith(suf) && palavra.length - suf.length >= 4) {
                return palavra.substring(0, palavra.length - suf.length)
            }
        }
        return palavra
    }

    private fun ehSiglaOriginal(original: String, siglasExtras: Set<String>): Boolean {
        val n = normalizar(original)
        if (n in SIGLAS_CONHECIDAS || n in siglasExtras) return true
        return SIGLA_MISTA.matches(original) || SIGLA_DIGITO.matches(original)
    }

    fun tokenizar(texto: String, siglasExtras: Set<String> = emptySet()): List<String> {
        val tokens = mutableListOf<String>()
        val nfc = Normalizer.normalize(texto, Normalizer.Form.NFC)
        for (match in TOKEN_BRUTO.findAll(nfc)) {
            val bruto = match.value
            if (ehSiglaOriginal(bruto, siglasExtras)) {
                tokens.add(normalizar(bruto))
                continue
            }
            for (parte in normalizar(bruto).split("-")) {
                if (parte.isEmpty()) continue
                if (SO_DIGITOS.matches(parte)) {
                    tokens.add(parte)
                    continue
                }
                if (parte.length < 2 || parte in STOPWORDS) continue
                tokens.add(radical(parte))
            }
        }
        return tokens
    }

    fun dividirFrases(texto: String): List<String> =
        texto.replace(Regex("\\s+\\n"), "\n")
            .split(QUEBRA_FRASE)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun contarPalavras(frase: String): Int = PALAVRA_REGEX.findAll(frase).count()
}
