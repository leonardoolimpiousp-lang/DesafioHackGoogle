"use client";
/**
 * Modo Paciente (P0-4): lê a fonte (ficha ou resposta), pede a tela a POST /api/paciente
 * no nível escolhido e mostra na folha do paciente.
 */
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { LanguageLevel } from "@/components/ui/LanguageLevel";
import { PatientView } from "@/components/ui/PatientView";
import type { PacienteRequest } from "@/lib/contracts";
import { lerFontePaciente } from "@/lib/handoff";
import { lerRespostaPaciente } from "@/lib/paciente/tela";
import type { FontePaciente, NivelLinguagem, TelaPaciente } from "@/lib/types";
import styles from "./ModoPaciente.module.css";

const CARREGANDO = "Preparando a explicação…";

export function ModoPaciente() {
  const params = useSearchParams();
  const router = useRouter();
  /** undefined = ainda lendo (sessionStorage só existe no navegador); null = nada foi enviado */
  const [fonte, setFonte] = useState<FontePaciente | null | undefined>(undefined);
  const [nivel, setNivel] = useState<NivelLinguagem>("simples");
  const [tentativa, setTentativa] = useState(0);
  const [tela, setTela] = useState<TelaPaciente | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    setFonte(lerFontePaciente(new URLSearchParams(params.toString())));
  }, [params]);

  useEffect(() => {
    if (!fonte) return;
    const controle = new AbortController();
    setCarregando(true);
    setErro(null);
    (async () => {
      try {
        const corpoPedido: PacienteRequest = { fonte, nivel };
        const r = await fetch("/api/paciente", {
          method: "POST",
          headers: { "content-type": "application/json" },
          body: JSON.stringify(corpoPedido),
          signal: controle.signal,
        });
        let corpo: unknown = null;
        try {
          corpo = await r.json();
        } catch {
          corpo = null;
        }
        if (controle.signal.aborted) return;
        if (corpo === null) {
          setErro(`O serviço de explicação não respondeu (código ${r.status}).`);
        } else {
          const lido = lerRespostaPaciente(corpo);
          if ("tela" in lido) setTela(lido.tela);
          else setErro(lido.erro);
        }
      } catch {
        if (controle.signal.aborted) return;
        setErro("Sem conexão com o servidor.");
      }
      setCarregando(false);
    })();
    return () => controle.abort();
  }, [fonte, nivel, tentativa]);

  const voltar = useCallback(() => {
    if (window.history.length > 1) router.back();
    else router.push(fonte?.tipo === "ficha" ? `/vacinas/${encodeURIComponent(fonte.slug)}` : "/");
  }, [router, fonte]);

  if (fonte === undefined) {
    return <p role="status">{CARREGANDO}</p>;
  }

  if (fonte === null) {
    return (
      <section aria-labelledby="sem-fonte" className={styles.semFonte}>
        <h1 id="sem-fonte">Nada para mostrar ao paciente</h1>
        <p>
          Esta tela abre a partir de uma ficha de vacina ou de uma resposta. Volte para o profissional e toque em
          “Mostrar ao paciente”.
        </p>
        <Link href="/" className="btn btn-primary">
          Ir para a busca de vacinas
        </Link>
      </section>
    );
  }

  const titulo = tela?.titulo ?? (erro ? "Não foi possível preparar a explicação" : CARREGANDO);

  const painelErro = erro ? (
    <div className={styles.erro}>
      <p>{erro} Tente de novo ou volte para o profissional.</p>
      <button type="button" className={styles.botao} onClick={() => setTentativa((t) => t + 1)}>
        Tentar de novo
      </button>
    </div>
  ) : null;

  // Região live sempre montada (anúncios confiáveis). Sem tela, o erro aparece depois do título.
  let anuncio: string | null = null;
  if (carregando) anuncio = CARREGANDO;
  else if (erro && !tela) anuncio = `Não foi possível preparar a explicação. ${erro}`;

  return (
    <PatientView
      titulo={titulo}
      blocos={tela?.blocos}
      paginasFonte={tela?.paginasFonte}
      onVoltar={voltar}
      ocupado={carregando}
      controles={
        <>
          <LanguageLevel valor={nivel} onChange={setNivel} />
          <div aria-live="polite" className={styles.status}>
            {anuncio ? (
              <p className={carregando && tela ? styles.carregando : "visually-hidden"}>{anuncio}</p>
            ) : null}
            {tela ? painelErro : null}
          </div>
          {fonte.tipo === "ficha" ? (
            <Link href={`/paciente/cartao?ficha=${encodeURIComponent(fonte.slug)}`} className={styles.linkCartao}>
              Cartão pós-vacina
            </Link>
          ) : null}
        </>
      }
    >
      {tela ? null : painelErro}
    </PatientView>
  );
}
