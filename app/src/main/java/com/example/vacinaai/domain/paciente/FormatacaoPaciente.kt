package com.example.vacinaai.domain.paciente

import java.util.Calendar
import java.util.TimeZone

/**
 * Formatação de datas e páginas para o Modo Paciente.
 * Datas trafegam como ISO "AAAA-MM-DD" e aparecem como "DD/MM/AAAA".
 */
object FormatacaoPaciente {
    private val ISO_DATA = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")

    /** true se for uma data de calendário real no formato AAAA-MM-DD. */
    fun ehDataIso(valor: String): Boolean {
        val m = ISO_DATA.matchEntire(valor) ?: return false
        val ano = m.groupValues[1].toIntOrNull() ?: return false
        val mes = m.groupValues[2].toIntOrNull() ?: return false
        val dia = m.groupValues[3].toIntOrNull() ?: return false
        if (mes !in 1..12 || dia !in 1..31) return false

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            isLenient = false
            clear()
            set(ano, mes - 1, dia)
        }
        return try {
            cal.get(Calendar.YEAR) == ano &&
                cal.get(Calendar.MONTH) == mes - 1 &&
                cal.get(Calendar.DAY_OF_MONTH) == dia
        } catch (_: Exception) {
            false
        }
    }

    /** "2027-03-15" → "15/03/2027". Lança erro se a data for inválida (nunca "adivinha"). */
    fun formatarDataBR(iso: String): String {
        require(ehDataIso(iso)) { "Data inválida: $iso" }
        val partes = iso.split("-")
        return "${partes[2]}/${partes[1]}/${partes[0]}"
    }

    /** [287, 83, 84, 84] → "83, 84 e 287". Ordena e remove repetidas. */
    fun formatarPaginas(paginas: List<Int>): String {
        val unicas = paginas.distinct().sorted().map { it.toString() }
        if (unicas.size <= 1) return unicas.joinToString("")
        return "${unicas.dropLast(1).joinToString(", ")} e ${unicas.last()}"
    }
}
