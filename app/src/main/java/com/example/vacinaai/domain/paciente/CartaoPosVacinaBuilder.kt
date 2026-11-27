package com.example.vacinaai.domain.paciente

import com.example.vacinaai.domain.model.CartaoPosVacina
import com.example.vacinaai.domain.model.PictogramaId
import com.example.vacinaai.domain.model.ProximaDose

/**
 * Monta o cartão pós-vacina (P0-5) de forma determinística, sem IA.
 * - "normal": apenas para vacinas cujo manual detalha evolução esperada (BCG, § 12.2.1, p. 181).
 * - "alarme": orientações gerais fixas.
 * - "proximaDose": preenchida pelo profissional; nunca calculada por IA.
 */
object CartaoPosVacinaBuilder {
    val NORMAL_POR_VACINA: Map<String, List<OrientacaoFixa>> = mapOf(
        "bcg" to listOf(
            OrientacaoFixa(
                pictograma = PictogramaId.INCHACO,
                texto = "Logo depois da vacina, aparece uma bolinha branca no local.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Não aperte a bolinha. Ela some sozinha.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Depois de 3 a 4 semanas, surge um caroço no local.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Entre 4 e 5 semanas, o caroço vira uma ferida com pus.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Depois vira uma ferida aberta pequena, de 4 a 10 mm.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Entre 6 e 12 semanas, forma uma casca e a ferida cicatriza.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Não cubra a ferida e não use compressas.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Limpe o local só com água e sabão.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Não passe remédio e não faça curativo.",
                secao = "12.2.1",
                pagina = 181,
            ),
            OrientacaoFixa(
                pictograma = null,
                texto = "Algumas crianças não ficam com marca. Não precisa vacinar de novo.",
                secao = "12.2.1",
                pagina = 181,
            ),
        ),
    )

    fun montarCartao(slug: String, proximaDose: ProximaDose? = null): CartaoPosVacina {
        val normal = NORMAL_POR_VACINA[slug]
        val paginas = buildList {
            addAll(OrientacoesFixas.paginasDe(OrientacoesFixas.ESPERA))
            if (normal != null) addAll(OrientacoesFixas.paginasDe(normal))
            addAll(OrientacoesFixas.paginasDe(OrientacoesFixas.ALARME))
            addAll(OrientacoesFixas.paginasDe(OrientacoesFixas.RETORNO))
        }.distinct().sorted()

        return CartaoPosVacina(
            vacinaSlug = slug,
            normal = normal?.let { OrientacoesFixas.paraBlocos(it) },
            alarme = OrientacoesFixas.paraBlocos(OrientacoesFixas.ALARME),
            proximaDose = proximaDose,
            paginasFonte = paginas,
        )
    }

    fun lerProximaDose(rotulo: String, data: String): ProximaDose? {
        val r = rotulo.trim()
        val d = data.trim()
        if (r.isEmpty()) return null
        if (d.isEmpty()) return ProximaDose(rotulo = r)
        require(FormatacaoPaciente.ehDataIso(d)) { "Data da próxima dose inválida: $d" }
        return ProximaDose(rotulo = r, data = d)
    }
}
