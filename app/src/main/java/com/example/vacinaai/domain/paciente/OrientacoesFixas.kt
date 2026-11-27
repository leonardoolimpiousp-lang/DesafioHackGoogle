package com.example.vacinaai.domain.paciente

import com.example.vacinaai.domain.model.BlocoPaciente
import com.example.vacinaai.domain.model.PictogramaId

data class OrientacaoFixa(
    val pictograma: PictogramaId?,
    val texto: String,
    val secao: String,
    val pagina: Int,
)

/**
 * Orientações FIXAS gerais do cartão pós-vacina (P0-5).
 * Não passam por IA; cada item traz seção e página impressa do manual (2024).
 */
object OrientacoesFixas {
    val ESPERA: List<OrientacaoFixa> = listOf(
        OrientacaoFixa(
            pictograma = PictogramaId.AGUARDAR,
            texto = "Desmaio pode acontecer até 15 minutos depois da vacina.",
            secao = "7.7",
            pagina = 84,
        ),
        OrientacaoFixa(
            pictograma = PictogramaId.DESMAIO,
            texto = "Se sentir tontura, fique sentado ou deitado.",
            secao = "7.7",
            pagina = 84,
        ),
        OrientacaoFixa(
            pictograma = null,
            texto = "Essa tontura vem do medo da agulha, não da vacina.",
            secao = "7.7",
            pagina = 84,
        ),
    )

    val ALARME: List<OrientacaoFixa> = listOf(
        OrientacaoFixa(
            pictograma = PictogramaId.FALTA_AR,
            texto = "Falta de ar ou dificuldade para respirar.",
            secao = "Apêndice B",
            pagina = 287,
        ),
        OrientacaoFixa(
            pictograma = PictogramaId.ALERGIA,
            texto = "Coceira, vermelhidão ou placas pelo corpo.",
            secao = "Apêndice B",
            pagina = 287,
        ),
        OrientacaoFixa(
            pictograma = PictogramaId.INCHACO,
            texto = "Inchaço que se espalha pelo corpo.",
            secao = "Apêndice B",
            pagina = 287,
        ),
        OrientacaoFixa(
            pictograma = PictogramaId.ALARME,
            texto = "Reação alérgica forte é urgente. Ligue 192, o Samu.",
            secao = "Apêndice B",
            pagina = 287,
        ),
        OrientacaoFixa(
            pictograma = null,
            texto = "A reação alérgica forte costuma aparecer nas primeiras 2 horas.",
            secao = "Glossário",
            pagina = 272,
        ),
        OrientacaoFixa(
            pictograma = PictogramaId.RETORNO,
            texto = "Se tiver alguma reação depois da vacina, volte à unidade de saúde.",
            secao = "7.6",
            pagina = 84,
        ),
    )

    val RETORNO: List<OrientacaoFixa> = listOf(
        OrientacaoFixa(
            pictograma = PictogramaId.CALENDARIO,
            texto = "A data da próxima dose fica anotada a lápis no seu cartão de vacinação.",
            secao = "Quadro 9",
            pagina = 83,
        ),
        OrientacaoFixa(
            pictograma = PictogramaId.RETORNO,
            texto = "É importante voltar na data marcada.",
            secao = "Quadro 9",
            pagina = 83,
        ),
        OrientacaoFixa(
            pictograma = null,
            texto = "Guarde bem o seu cartão de vacinação.",
            secao = "7.6",
            pagina = 84,
        ),
    )

    fun paginasDe(lista: List<OrientacaoFixa>): List<Int> = lista.map { it.pagina }

    fun paraBlocos(lista: List<OrientacaoFixa>): List<BlocoPaciente> =
        lista.map { BlocoPaciente(pictograma = it.pictograma, texto = it.texto) }
}
