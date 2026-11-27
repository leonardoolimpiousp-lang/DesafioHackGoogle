package com.example.vacinaai.domain.rag

import com.example.vacinaai.domain.model.Confianca
import com.example.vacinaai.domain.model.RespostaRag

/**
 * Recusa honesta (P0-3). Mensagem fixa: nunca traz número de dose, idade ou intervalo.
 */
object RecusaManual {
    const val MENSAGEM_RECUSA =
        "O manual não traz essa informação. Consulte o Calendário Nacional de Vacinação vigente, " +
            "as notas técnicas do Programa Nacional de Imunizações (PNI) e a coordenação de imunização " +
            "do seu município ou estado."

    fun respostaRecusa(): RespostaRag = RespostaRag(
        resposta = MENSAGEM_RECUSA,
        citacoes = emptyList(),
        constaNoManual = false,
        confianca = Confianca.BAIXA,
    )
}
