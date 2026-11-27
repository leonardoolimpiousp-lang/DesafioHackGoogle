"use client";

/**
 * Resposta da IA para a pergunta livre (design system §3.4, contrato NDJSON em lib/contracts.ts).
 * - "status" vira texto na região aria-live; "delta" aparece como provisório (aria-busy);
 * - "final" substitui tudo; consta_no_manual=false mostra NotInManual e descarta os deltas;
 * - erro de rede mostra a mensagem de sem conexão e "Tentar de novo".
 */
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import type { Citacao, RespostaRAG } from "@/lib/types";
import type { PerguntarEvento } from "@/lib/contracts";
import { salvarFontePaciente, urlPaciente } from "@/lib/handoff";
import { lerEventos } from "@/components/profissional/ndjson";
import { anexarTrechos, citacoesUnicas, separarPrimeiraFrase } from "@/components/profissional/resposta";
import FeedbackResposta from "@/components/profissional/FeedbackResposta";
import { IconeAlerta, IconeSemConexao, IconeTela } from "@/components/profissional/Icones";
import CitationChip from "./CitationChip";
import NotInManual from "./NotInManual";
import styles from "./AiAnswer.module.css";

type CodigoErro = Extract<PerguntarEvento, { type: "erro" }>["codigo"];

type Estado =
  | { fase: "carregando"; status: string; provisorio: string }
  | { fase: "sucesso"; resposta: RespostaRAG; citacoes: Citacao[] }
  | { fase: "erro"; codigo: CodigoErro; mensagem: string };

const STATUS_INICIAL = "Consultando o manual…";
const MSG_SEM_CONEXAO = "Sem conexão. As fichas continuam disponíveis; perguntas livres precisam de internet.";

function mensagemErro(codigo: CodigoErro, doServidor: string): string {
  if (codigo === "sem_conexao") return MSG_SEM_CONEXAO;
  if (doServidor) return doServidor;
  if (codigo === "limite") return "Muitas perguntas em pouco tempo. Espere um minuto e tente de novo.";
  if (codigo === "entrada_invalida") return "Não foi possível entender a pergunta. Reescreva com mais detalhes.";
  return "Não foi possível consultar o manual agora. Tente de novo em instantes.";
}

export default function AiAnswer({ pergunta }: { pergunta: string }) {
  const router = useRouter();
  const [estado, setEstado] = useState<Estado>({ fase: "carregando", status: STATUS_INICIAL, provisorio: "" });
  const [tentativa, setTentativa] = useState(0);
  const tituloRef = useRef<HTMLHeadingElement>(null);

  useEffect(() => {
    const controle = new AbortController();
    setEstado({ fase: "carregando", status: STATUS_INICIAL, provisorio: "" });

    async function consultar() {
      if (typeof navigator !== "undefined" && navigator.onLine === false) {
        setEstado({ fase: "erro", codigo: "sem_conexao", mensagem: MSG_SEM_CONEXAO });
        return;
      }
      let res: Response;
      try {
        res = await fetch("/api/perguntar", {
          method: "POST",
          headers: { "content-type": "application/json", accept: "application/x-ndjson" },
          body: JSON.stringify({ pergunta }),
          signal: controle.signal,
        });
      } catch {
        if (!controle.signal.aborted) {
          setEstado({ fase: "erro", codigo: "sem_conexao", mensagem: MSG_SEM_CONEXAO });
        }
        return;
      }

      const ehNdjson = (res.headers.get("content-type") ?? "").includes("ndjson");
      if (!res.body || (!res.ok && !ehNdjson)) {
        const codigo: CodigoErro = res.status === 429 ? "limite" : res.status === 400 ? "entrada_invalida" : "interno";
        setEstado({ fase: "erro", codigo, mensagem: mensagemErro(codigo, "") });
        return;
      }

      let provisorio = "";
      try {
        for await (const ev of lerEventos(res.body)) {
          if (controle.signal.aborted) return;
          if (ev.type === "status") {
            setEstado({ fase: "carregando", status: ev.mensagem, provisorio });
          } else if (ev.type === "delta") {
            provisorio += ev.texto;
            setEstado((e) => ({ fase: "carregando", status: e.fase === "carregando" ? e.status : STATUS_INICIAL, provisorio }));
          } else if (ev.type === "final") {
            setEstado({
              fase: "sucesso",
              resposta: ev.resposta,
              citacoes: citacoesUnicas(anexarTrechos(ev.resposta.citacoes, ev.trechos)),
            });
            return;
          } else {
            setEstado({ fase: "erro", codigo: ev.codigo, mensagem: mensagemErro(ev.codigo, ev.mensagem) });
            return;
          }
        }
        // stream acabou sem "final": não mostramos o texto provisório como se fosse verdade
        setEstado({ fase: "erro", codigo: "interno", mensagem: "A resposta foi interrompida antes de ser conferida." });
      } catch {
        if (!controle.signal.aborted) {
          setEstado({ fase: "erro", codigo: "sem_conexao", mensagem: MSG_SEM_CONEXAO });
        }
      }
    }

    void consultar();
    return () => controle.abort();
  }, [pergunta, tentativa]);

  function mostrarAoPaciente(resposta: RespostaRAG) {
    const fonte = { tipo: "resposta" as const, pergunta, resposta };
    salvarFontePaciente(fonte);
    router.push(urlPaciente(fonte));
  }

  const carregando = estado.fase === "carregando";

  return (
    <section className={styles.resposta} aria-labelledby="titulo-resposta">
      <h2 id="titulo-resposta" ref={tituloRef} tabIndex={-1} className={styles.titulo}>
        Resposta do manual
      </h2>

      <div aria-live="polite" aria-busy={carregando} className={styles.regiao}>
        {estado.fase === "carregando" && (
          <div className={styles.carregando}>
            <p className={styles.status}>
              <span className={styles.indicador} aria-hidden="true" />
              {estado.status}
            </p>
            {estado.provisorio && (
              <div className={styles.provisorio}>
                <p className={styles.provisorioRotulo}>Texto provisório, ainda sendo conferido com o manual:</p>
                <p className={styles.provisorioTexto}>{estado.provisorio}</p>
              </div>
            )}
          </div>
        )}

        {estado.fase === "erro" && (
          <div className={styles.erro}>
            {estado.codigo === "sem_conexao" ? (
              <IconeSemConexao className={styles.iconeErro} />
            ) : (
              <IconeAlerta className={styles.iconeErro} />
            )}
            <div>
              <p className={styles.erroTexto}>{estado.mensagem}</p>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => {
                  setTentativa((t) => t + 1);
                  tituloRef.current?.focus();
                }}
              >
                Tentar de novo
              </button>
            </div>
          </div>
        )}

        {estado.fase === "sucesso" &&
          (estado.resposta.consta_no_manual ? (
            <RespostaComFonte resposta={estado.resposta} citacoes={estado.citacoes} />
          ) : (
            <NotInManual nivelTitulo="h3" />
          ))}
      </div>

      {estado.fase === "sucesso" && (
        <div className={styles.acoes}>
          {estado.resposta.consta_no_manual && (
            <button type="button" className="btn btn-primary" onClick={() => mostrarAoPaciente(estado.resposta)}>
              <IconeTela />
              Mostrar ao paciente
            </button>
          )}
          <FeedbackResposta pergunta={pergunta} />
        </div>
      )}
    </section>
  );
}

function RespostaComFonte({ resposta, citacoes }: { resposta: RespostaRAG; citacoes: Citacao[] }) {
  const { primeira, resto } = separarPrimeiraFrase(resposta.resposta);
  return (
    <div className={styles.final}>
      <p className={styles.direta}>
        <strong>{primeira}</strong>
      </p>
      {resto && <p className={styles.detalhe}>{resto}</p>}
      {resposta.confianca === "baixa" && (
        <p className={styles.confianca}>
          <IconeAlerta className={styles.iconeConfianca} />
          Confiança baixa: confira o trecho original antes de usar.
        </p>
      )}
      {citacoes.length > 0 && (
        <div className={styles.fontes}>
          <h3 className={styles.fontesTitulo}>{citacoes.length === 1 ? "Fonte" : "Fontes"}</h3>
          <ul className={styles.fontesLista}>
            {citacoes.map((c) => (
              <li key={`${c.secao}-${c.pagina}-${c.paginaFim ?? ""}`}>
                <CitationChip citacao={c} />
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
