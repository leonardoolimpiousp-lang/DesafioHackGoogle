const pptxgen = require("pptxgenjs");
const fs = require("fs");
const React = require("react");
const ReactDOMServer = require("react-dom/server");
const sharp = require("sharp");
const fa = require("react-icons/fa");

const content = JSON.parse(fs.readFileSync(process.argv[2], "utf-8"));
const outputPath = process.argv[3];
const { theme } = content;

const makeShadow = () => ({ type: "outer", color: "000000", blur: 6, offset: 2, angle: 135, opacity: 0.12 });

function estimateLines(text, fontSize, boxWidthInches) {
  const charsPerLine = Math.floor(boxWidthInches * (96 / fontSize) * 1.12);
  return text.split("\n").reduce((t, line) => t + Math.max(1, Math.ceil(line.length / Math.max(1, charsPerLine))), 0);
}
function lineHeightIn(fs_) {
  if (fs_ <= 8) return 0.16; if (fs_ <= 9) return 0.18; if (fs_ <= 10) return 0.2; if (fs_ <= 11) return 0.22;
  if (fs_ <= 12) return 0.23; if (fs_ <= 14) return 0.26; if (fs_ <= 16) return 0.29; if (fs_ <= 18) return 0.32;
  if (fs_ <= 20) return 0.35; if (fs_ <= 24) return 0.41; if (fs_ <= 28) return 0.46; if (fs_ <= 30) return 0.49;
  if (fs_ <= 36) return 0.58; if (fs_ <= 40) return 0.64; return 0.85;
}
function textHeight(text, fontSize, boxWidth) { return estimateLines(text, fontSize, boxWidth) * lineHeightIn(fontSize); }

async function icon(Comp, color, size = 256) {
  const svg = ReactDOMServer.renderToStaticMarkup(React.createElement(Comp, { color: "#" + color, size: String(size) }));
  const png = await sharp(Buffer.from(svg)).png().toBuffer();
  return "image/png;base64," + png.toString("base64");
}

const pres = new pptxgen();
pres.layout = "LAYOUT_16x9";
// Atkinson Hyperlegible (design system) é mais larga que a Calibri original: reduz o corpo em 6% e pede auto-ajuste.
const FONT_SCALE = 0.94;
const _addSlide = pres.addSlide.bind(pres);
pres.addSlide = (...a) => {
  const sl = _addSlide(...a);
  const _addText = sl.addText.bind(sl);
  const sc = (o) => { if (o && o.fontSize) o.fontSize = Math.round(o.fontSize * FONT_SCALE * 2) / 2; return o; };
  sl.addText = (t, o) => { if (Array.isArray(t)) t.forEach(r => r && r.options && sc(r.options)); return _addText(t, Object.assign({ fit: "shrink" }, sc(o || {}))); };
  return sl;
};
pres.author = "Time VacinAI";
pres.title = "VacinAI — Pitch";

function addHeadline(slide, text, maxFontSize, color, yStart, opts = {}) {
  const y = yStart || 0.75;
  const x = opts.x || 0.7, w = opts.w || 8.6;
  const fontSize = text.length > 90 ? Math.min(maxFontSize, 20)
    : text.length > 70 ? Math.min(maxFontSize, 22)
    : text.length > 50 ? Math.min(maxFontSize, 26)
    : text.length > 35 ? Math.min(maxFontSize, 30) : maxFontSize;
  const h = Math.max(0.5, textHeight(text, fontSize, w) + 0.1);
  slide.addText(text, { x, y, w, h, fontSize, fontFace: theme.font_header, color: color || theme.text_dark, bold: true, margin: 0, valign: "top", align: opts.align || "left" });
  return y + h;
}
function addSectionLabel(slide, label, color) {
  slide.addText(label, { x: 0.7, y: 0.3, w: 8, h: 0.25, fontSize: 9, color: color || theme.text_muted, fontFace: theme.font_body, bold: true, margin: 0 });
}
function addFooter(slide, n, dark) {
  slide.addShape(pres.shapes.RECTANGLE, { x: 0, y: 5.45, w: 10, h: 0.175, fill: { color: dark ? theme.secondary : theme.primary } });
  slide.addText("VacinAI · projeto independente de hackathon, não oficial", { x: 0.7, y: 5.45, w: 6, h: 0.175, fontSize: 7, color: "FFFFFF", fontFace: theme.font_body, valign: "middle", margin: 0 });
  slide.addText(String(n), { x: 9.3, y: 5.45, w: 0.5, h: 0.175, fontSize: 9, color: "FFFFFF", fontFace: theme.font_body, align: "center", valign: "middle", margin: 0 });
}
function srcNote(slide, text, color, y) {
  slide.addText(text, { x: 0.7, y: y || 5.08, w: 8.6, h: 0.3, fontSize: 8, italic: true, color: color || theme.text_muted, fontFace: theme.font_body, margin: 0, valign: "bottom" });
}

(async () => {
  const I = {};
  const need = {
    syringe: [fa.FaSyringe, theme.accent], warnA: [fa.FaExclamationTriangle, theme.accent],
    gift: [fa.FaGift, theme.secondary], map: [fa.FaMapMarkedAlt, theme.secondary], hosp: [fa.FaHospital, theme.secondary], child: [fa.FaChild, theme.secondary],
    nurse: [fa.FaUserNurse, "FFFFFF"], walk: [fa.FaWalking, "FFFFFF"], quote: [fa.FaQuoteLeft, theme.secondary],
    search: [fa.FaSearch, "FFFFFF"], comments: [fa.FaComments, "FFFFFF"], idcard: [fa.FaIdCard, "FFFFFF"], heart: [fa.FaHandHoldingHeart, "FFFFFF"],
    bulb: [fa.FaLightbulb, theme.accent], book: [fa.FaBookMedical, theme.secondary], access: [fa.FaUniversalAccess, theme.secondary],
    card2: [fa.FaClipboardList, theme.secondary], coach: [fa.FaUserFriends, theme.secondary], shield: [fa.FaShieldAlt, theme.accent],
    robot: [fa.FaRobot, theme.accent], virus: [fa.FaVirus, theme.accent], bolt: [fa.FaBolt, theme.accent], clock: [fa.FaClock, theme.secondary],
    users: [fa.FaUsers, theme.accent], gem: [fa.FaGem, theme.accent], mail: [fa.FaEnvelope, theme.accent], camera: [fa.FaCamera, "7A8E9B"],
    userc: [fa.FaUserCircle, "A9BCC8"], check: [fa.FaCheckCircle, theme.secondary], times: [fa.FaTimesCircle, theme.warn],
  };
  for (const k of Object.keys(need)) I[k] = await icon(need[k][0], need[k][1]);

  let n = 0;
  // ---------- 1. TITLE ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_dark };
    s.addShape(pres.shapes.RECTANGLE, { x: 0, y: 0, w: 10, h: 0.08, fill: { color: theme.accent } });
    s.addImage({ data: I.syringe, x: 4.6, y: 0.75, w: 0.8, h: 0.8 });
    s.addText("VacinAI", { x: 0.8, y: 1.65, w: 8.4, h: 1.1, fontSize: 60, bold: true, fontFace: theme.font_header, color: theme.text_light, align: "center", margin: 0 });
    s.addText("A vacina é de graça. A confiança precisa de ajuda.", { x: 1.0, y: 2.8, w: 8, h: 0.5, fontSize: 22, color: theme.accent, fontFace: theme.font_header, italic: true, align: "center", margin: 0 });
    s.addShape(pres.shapes.RECTANGLE, { x: 4.2, y: 3.45, w: 1.6, h: 0.04, fill: { color: theme.accent } });
    s.addText("Assistente de IA para enfermeiros e agentes comunitários de saúde: respostas do Manual de Normas e Procedimentos para Vacinação com seção e página, e explicações que o paciente entende.",
      { x: 1.2, y: 3.65, w: 7.6, h: 0.75, fontSize: 14, color: "E6EEF2", fontFace: theme.font_body, align: "center", margin: 0 });
    s.addText("Desafio Empreende com IA · Google Campus São Paulo · Desafio “Vacinação Segura: Informação para Profissionais e Cidadãos”",
      { x: 0.8, y: 4.75, w: 8.4, h: 0.35, fontSize: 10, color: "A9BCC8", fontFace: theme.font_body, align: "center", margin: 0 });
    addFooter(s, n, true);
  }

  // ---------- 2. PROBLEMA ESPECÍFICO (dark) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_dark };
    s.addText("01 Problema específico", { x: 0.7, y: 0.3, w: 8, h: 0.25, fontSize: 9, color: theme.accent, fontFace: theme.font_body, bold: true, margin: 0 });
    let y = addHeadline(s, "A meta é 95%. Em 2025, só 2 vacinas de bebê chegaram lá.", 30, theme.text_light, 0.65);
    const ctx = [
      { text: "Problema geral: ", options: { bold: true, color: theme.accent } },
      { text: "como a IA pode levar informação segura sobre vacinação a profissionais e cidadãos?", options: { breakLine: true } },
      { text: "Nosso recorte: ", options: { bold: true, color: theme.accent } },
      { text: "na UBS, enfermeiros e ACS precisam de resposta técnica confiável em segundos e das palavras certas para quem duvida. Hoje não têm nem uma coisa nem outra." },
    ];
    const ctxH = 0.95;
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y: y + 0.12, w: 8.6, h: ctxH, fill: { color: "FFFFFF", transparency: 90 } });
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y: y + 0.12, w: 0.07, h: ctxH, fill: { color: theme.accent } });
    s.addText(ctx, { x: 0.95, y: y + 0.17, w: 8.2, h: ctxH - 0.1, fontSize: 13, color: "D5DEE4", fontFace: theme.font_body, margin: 0, valign: "middle", paraSpaceAfter: 4 });
    y = y + 0.12 + ctxH + 0.22;
    const cards = [
      ["79,9% → 51,4%", "2ª dose da tríplice viral em menores de 1 ano, de 2015 a 2021", "TCU, 2022"],
      ["2019", "Brasil perde a certificação de eliminação do sarampo: 21,7 mil casos", "Ministério da Saúde"],
      ["Só 2", "vacinas de bebê (BCG e hepatite B) bateram a meta de 95% em 2025 (dados preliminares)", "Painel MS, jan/2026"],
    ];
    const gap = 0.2, cw = (8.6 - gap * 2) / 3, ch = 5.25 - y;
    cards.forEach((c, i) => {
      const x = 0.7 + i * (cw + gap);
      s.addShape(pres.shapes.RECTANGLE, { x, y, w: cw, h: ch, fill: { color: theme.primary } });
      s.addShape(pres.shapes.RECTANGLE, { x, y, w: cw, h: 0.06, fill: { color: theme.accent } });
      s.addText(c[0], { x: x + 0.15, y: y + 0.15, w: cw - 0.3, h: 0.5, fontSize: c[0].length > 10 ? 19 : 24, bold: true, color: theme.accent, fontFace: theme.font_header, margin: 0 });
      s.addText(c[1], { x: x + 0.15, y: y + 0.68, w: cw - 0.3, h: ch - 1.05, fontSize: 12, color: "FFFFFF", fontFace: theme.font_body, margin: 0, valign: "top" });
      s.addText(c[2], { x: x + 0.15, y: y + ch - 0.32, w: cw - 0.3, h: 0.22, fontSize: 8, italic: true, color: "CFE0EA", fontFace: theme.font_body, margin: 0 });
    });
    addFooter(s, n, true);
  }

  // ---------- 3. NÃO É CUSTO NEM ACESSO (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "Não é preço. Não é falta de vacina.");
    let y = addHeadline(s, "O SUS já resolveu o preço e a distância: a vacina é de graça e fica perto de casa.", 28, theme.text_dark, 0.7);
    y += 0.3;
    const cards = [
      [I.gift, "48", "imunobiológicos gratuitos no PNI: 31 vacinas, 13 soros e 4 imunoglobulinas"],
      [I.map, "~38 mil", "salas de vacina no país, chegando a 50 mil pontos em campanhas"],
      [I.hosp, "52", "Centros de Referência para Imunobiológicos Especiais (CRIE)"],
      [I.child, "−86%", "crianças “dose zero”: de ~360 mil (2023) para ~50 mil (2025)*"],
    ];
    const gap = 0.18, cw = (8.6 - gap * 3) / 4, ch = Math.min(4.75 - y, 2.75);
    cards.forEach((c, i) => {
      const x = 0.7 + i * (cw + gap);
      s.addShape(pres.shapes.RECTANGLE, { x, y, w: cw, h: ch, fill: { color: "FFFFFF" }, shadow: makeShadow() });
      s.addShape(pres.shapes.RECTANGLE, { x, y, w: cw, h: 0.06, fill: { color: theme.secondary } });
      s.addImage({ data: c[0], x: x + 0.18, y: y + 0.25, w: 0.42, h: 0.42 });
      s.addText(c[1], { x: x + 0.18, y: y + 0.78, w: cw - 0.3, h: 0.5, fontSize: 26, bold: true, color: theme.primary, fontFace: theme.font_header, margin: 0 });
      s.addText(c[2], { x: x + 0.18, y: y + 1.32, w: cw - 0.33, h: ch - 1.45, fontSize: 12, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "top" });
    });
    srcNote(s, "Fonte: Manual de Normas e Procedimentos para Vacinação (Ministério da Saúde, 2ª ed. rev., 2024), seção 1.4.1, p. 22, o mesmo documento que alimenta o VacinAI.  *Estimativas da OMS divulgadas pelo Ministério da Saúde (ago/2026).", theme.text_muted, 4.85);
    addFooter(s, n);
  }

  // ---------- 4. O GARGALO É CONFIANÇA (dark) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_dark };
    s.addImage({ data: I.warnA, x: 0.7, y: 0.42, w: 0.55, h: 0.55 });
    let y = addHeadline(s, "O gargalo é a confiança. Quem converte é o profissional de saúde.", 28, theme.text_light, 0.4, { x: 1.45, w: 7.85 });
    y = Math.max(y, 1.05) + 0.25;
    const cards = [
      ["67%", "dos brasileiros acreditam em ao menos uma informação falsa sobre vacinas. 13% já deixaram de vacinar a si ou a um dependente.", "SBIm/Avaaz/Ibope, 2019"],
      ["99,1% → 88,8%", "confiança dos brasileiros nas vacinas infantis, antes e depois da pandemia", "UNICEF, 2023"],
      ["~30%", "dos brasileiros estão fora da adesão plena às vacinas, e 9,2% pararam depois da pandemia", "Sou Ciência/Unifesp, 2026"],
    ];
    const gap = 0.2, cw = (8.6 - gap * 2) / 3, ch = 2.15;
    cards.forEach((c, i) => {
      const x = 0.7 + i * (cw + gap);
      s.addShape(pres.shapes.RECTANGLE, { x, y, w: cw, h: ch, fill: { color: theme.primary } });
      s.addShape(pres.shapes.RECTANGLE, { x, y, w: 0.06, h: ch, fill: { color: theme.accent } });
      s.addText(c[0], { x: x + 0.2, y: y + 0.12, w: cw - 0.3, h: 0.5, fontSize: c[0].length > 10 ? 19 : 24, bold: true, color: theme.accent, fontFace: theme.font_header, margin: 0 });
      s.addText(c[1], { x: x + 0.2, y: y + 0.65, w: cw - 0.32, h: ch - 1.0, fontSize: 11.5, color: "FFFFFF", fontFace: theme.font_body, margin: 0, valign: "top" });
      s.addText(c[2], { x: x + 0.2, y: y + ch - 0.3, w: cw - 0.3, h: 0.2, fontSize: 8, italic: true, color: "CFE0EA", fontFace: theme.font_body, margin: 0 });
    });
    y += ch + 0.2;
    const qh = 5.25 - y;
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y, w: 8.6, h: qh, fill: { color: "FFFFFF", transparency: 90 } });
    s.addText([
      { text: "A recomendação do profissional move a adesão. ", options: { bold: true, color: theme.accent } },
      { text: "Uma revisão sistemática encontra “forte consenso” sobre esse impacto, em diferentes populações e vacinas (Lin et al., Vaccines, 2021). A OMS define hesitação como recusa ", options: {} },
      { text: "apesar da disponibilidade", options: { italic: true } },
      { text: " da vacina.", options: {} },
    ], { x: 0.95, y: y + 0.05, w: 8.2, h: qh - 0.1, fontSize: 12, color: "D5DEE4", fontFace: theme.font_body, margin: 0, valign: "middle" });
    addFooter(s, n, true);
  }

  // ---------- 5. PERSONA (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "02 · Persona");
    let y = addHeadline(s, "Ana, enfermeira de UBS: sala de vacina cheia, nenhum minuto sobrando.", 28, theme.text_dark, 0.7);
    y += 0.2;
    // left profile card
    const lw = 3.3, lh = 5.0 - y;
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y, w: lw, h: lh, fill: { color: theme.primary } });
    s.addImage({ data: I.nurse, x: 0.9, y: y + 0.18, w: 0.5, h: 0.5 });
    s.addText("Ana, 34 · enfermeira da ESF, responsável pela sala de vacina", { x: 1.5, y: y + 0.15, w: lw - 0.95, h: 0.6, fontSize: 11.5, bold: true, color: "FFFFFF", fontFace: theme.font_body, margin: 0, valign: "middle" });
    s.addImage({ data: I.walk, x: 0.9, y: y + 0.9, w: 0.5, h: 0.5 });
    s.addText("Josué, 41 · ACS, microárea de até 750 pessoas*, visita casas todos os dias", { x: 1.5, y: y + 0.85, w: lw - 0.95, h: 0.62, fontSize: 11.5, bold: true, color: "FFFFFF", fontFace: theme.font_body, margin: 0, valign: "middle" });
    s.addText([
      { text: "Job to be done", options: { bold: true, color: theme.accent, breakLine: true } },
      { text: "Garantir a cobertura vacinal do território: aplicar, esclarecer cada paciente (qual vacina, por quê, quando não pode) e dominar a técnica (diluição, administração, contraindicações)." },
    ], { x: 0.9, y: y + 1.62, w: lw - 0.4, h: lh - 1.75, fontSize: 11, color: "D5DEE4", fontFace: theme.font_body, margin: 0, valign: "top" });
    // right: how she lives it
    const rx = 0.7 + lw + 0.25, rw = 8.6 - lw - 0.25;
    const items = [
      "Dúvida no meio do atendimento (intervalo, diluição, contraindicação): o manual tem 296 páginas, então ela acaba no Google ou no WhatsApp do colega.",
      "“Vi um médico num vídeo dizendo que essa vacina faz mal.” A mãe confia mais no vídeo do que na UBS.",
      "A explicação sai técnica e rápida. A paciente não entende e não volta para a 2ª dose.",
      "Descobrir o que falta na carteira exige fazer conta de idade, doses e intervalos.",
    ];
    const qH = 0.55;
    const listH = lh - qH - 0.15;
    s.addShape(pres.shapes.RECTANGLE, { x: rx, y, w: rw, h: listH, fill: { color: "FFFFFF" }, shadow: makeShadow() });
    s.addShape(pres.shapes.RECTANGLE, { x: rx, y, w: 0.07, h: listH, fill: { color: theme.secondary } });
    s.addText("Como vive o problema", { x: rx + 0.25, y: y + 0.1, w: rw - 0.4, h: 0.28, fontSize: 12, bold: true, color: theme.primary, fontFace: theme.font_body, margin: 0 });
    s.addText(items.map((t, i) => ({ text: "• " + t, options: { breakLine: i < items.length - 1 } })),
      { x: rx + 0.25, y: y + 0.4, w: rw - 0.4, h: listH - 0.45, fontSize: 10.5, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "top", paraSpaceAfter: 3 });
    const qy = y + listH + 0.15;
    s.addImage({ data: I.quote, x: rx, y: qy + 0.08, w: 0.3, h: 0.3 });
    s.addText("“Eu sei que a vacina é segura. O difícil é mostrar isso em poucos minutos para quem confia mais no vídeo do que em mim.”",
      { x: rx + 0.42, y: qy, w: rw - 0.45, h: qH, fontSize: 11.5, italic: true, color: theme.primary, fontFace: theme.font_header, margin: 0, valign: "middle" });
    srcNote(s, "Persona ilustrativa, construída a partir do desafio e da literatura.  *Parâmetro do Ministério da Saúde para a microárea do ACS.", theme.text_muted, 5.07);
    addFooter(s, n);
  }

  // ---------- 6. DORES / JORNADA (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "Dores e jornada");
    let y = addHeadline(s, "Quatro momentos do atendimento. Em cada um, uma chance de perder a vacina.", 28, theme.text_dark, 0.7);
    y += 0.25;
    const steps = [
      [I.search, "1 · Consultar", "Preciso de uma resposta confiável e rastreável em segundos.", "Manual de 296 p., busca em PDF, Google ou colega."],
      [I.comments, "2 · Explicar", "Linguagem para cada nível de letramento, com acessibilidade e imagens.", "Jargão técnico e nenhum material visual na hora."],
      [I.idcard, "3 · Checar a carteira", "O que falta para a idade, as doses e os intervalos.", "Conta manual, risco de erro, oportunidade perdida."],
      [I.heart, "4 · Convencer", "A hesitação vem de crenças e valores, não de falta de dado.", "Pouco tempo e pouco treino em comunicação."],
    ];
    const gap = 0.16, cw = (8.6 - gap * 3) / 4, ch = 4.62 - y;
    steps.forEach((st, i) => {
      const x = 0.7 + i * (cw + gap);
      s.addShape(pres.shapes.RECTANGLE, { x, y, w: cw, h: 0.55, fill: { color: theme.primary } });
      s.addImage({ data: st[0], x: x + 0.12, y: y + 0.13, w: 0.3, h: 0.3 });
      s.addText(st[1], { x: x + 0.5, y, w: cw - 0.55, h: 0.55, fontSize: 12, bold: true, color: "FFFFFF", fontFace: theme.font_body, margin: 0, valign: "middle" });
      s.addShape(pres.shapes.RECTANGLE, { x, y: y + 0.55, w: cw, h: ch - 0.55, fill: { color: "FFFFFF" }, shadow: makeShadow() });
      s.addText(st[2], { x: x + 0.14, y: y + 0.68, w: cw - 0.26, h: 0.95, fontSize: 11, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "top" });
      s.addImage({ data: I.times, x: x + 0.14, y: y + 1.72, w: 0.22, h: 0.22 });
      s.addText(st[3], { x: x + 0.42, y: y + 1.68, w: cw - 0.52, h: ch - 1.78, fontSize: 10.5, italic: true, color: "7A4F00", fontFace: theme.font_body, margin: 0, valign: "top" });
    });
    const by = 4.75;
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y: by, w: 8.6, h: 0.5, fill: { color: "E2F2E8" } });
    s.addText([
      { text: "Soluções de hoje: ", options: { bold: true, color: theme.primary } },
      { text: "PDF, grupo de WhatsApp, Google e chatbots genéricos. São rápidos, mas não mostram a fonte e não dão garantia." },
    ], { x: 0.9, y: by, w: 8.3, h: 0.5, fontSize: 11.5, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "middle" });
    addFooter(s, n);
  }

  // ---------- 7. E SE... (primary) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.primary };
    s.addImage({ data: I.bulb, x: 4.5, y: 0.65, w: 1, h: 1 });
    const hl = "E se cada resposta viesse com a página do manual, e cada paciente saísse entendendo?";
    s.addText(hl, { x: 1.0, y: 1.8, w: 8, h: 1.55, fontSize: 30, bold: true, fontFace: theme.font_header, color: "FFFFFF", align: "center", valign: "top", margin: 0 });
    s.addShape(pres.shapes.RECTANGLE, { x: 4.2, y: 3.5, w: 1.6, h: 0.04, fill: { color: theme.accent } });
    s.addText("Seria como ter ao lado um colega que leu o manual inteiro, nunca inventa e fala a língua de quem está sentado na cadeira de vacina.",
      { x: 1.3, y: 3.72, w: 7.4, h: 0.9, fontSize: 17, italic: true, color: "E6EEF2", fontFace: theme.font_body, align: "center", valign: "top", margin: 0 });
    addFooter(s, n, true);
  }

  // ---------- 8. SOLUÇÃO (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "03 · Solução");
    let y = addHeadline(s, "VacinAI: o manual oficial vira resposta citada e conversa que o paciente entende.", 26, theme.text_dark, 0.7);
    y += 0.18;
    const mods = [
      [I.book, "Modo Profissional", "MVP", "RAG só sobre o Manual de Normas (MS, 2024). Ficha da vacina: apresentação, composição, indicação, contraindicação, esquema, idade mínima, conservação, preparo e administração. Cita seção e página, ou avisa: “não consta no manual”."],
      [I.access, "Modo Paciente", "MVP", "“Mostrar a tela”: a mesma resposta em 3 níveis de linguagem, com pictogramas, efeitos adversos, sinais de alarme e data de retorno. Acessível, com leitura em voz alta."],
      [I.card2, "Carteira", "P1", "Simulação (mock) do Meu SUS Digital/RNDS: descobre as vacinas em atraso pela idade, pelas doses já tomadas e pelos intervalos."],
      [I.coach, "Coach anti-fake news", "V2", "O profissional descreve as crenças, os valores e os argumentos do paciente. A IA devolve um roteiro de entrevista motivacional e um role-play para treinar a conversa."],
    ];
    const gapX = 0.2, gapY = 0.15, cw = (8.6 - gapX) / 2, bottom = 4.85, ch = (bottom - y - gapY) / 2;
    mods.forEach((m, i) => {
      const x = 0.7 + (i % 2) * (cw + gapX), yy = y + Math.floor(i / 2) * (ch + gapY);
      const v2 = m[2] === "V2";
      s.addShape(pres.shapes.RECTANGLE, { x, y: yy, w: cw, h: ch, fill: { color: "FFFFFF" }, shadow: makeShadow() });
      s.addShape(pres.shapes.RECTANGLE, { x, y: yy, w: 0.07, h: ch, fill: { color: v2 ? theme.warn : theme.secondary } });
      s.addImage({ data: m[0], x: x + 0.2, y: yy + 0.13, w: 0.32, h: 0.32 });
      s.addText(m[1], { x: x + 0.6, y: yy + 0.1, w: cw - 1.4, h: 0.38, fontSize: 14, bold: true, color: theme.primary, fontFace: theme.font_header, margin: 0, valign: "middle" });
      s.addShape(pres.shapes.RECTANGLE, { x: x + cw - 0.72, y: yy + 0.15, w: 0.55, h: 0.26, fill: { color: v2 ? theme.warn : theme.secondary } });
      s.addText(m[2], { x: x + cw - 0.72, y: yy + 0.15, w: 0.55, h: 0.26, fontSize: 9, bold: true, color: "FFFFFF", align: "center", valign: "middle", fontFace: theme.font_body, margin: 0 });
      s.addText(m[3], { x: x + 0.2, y: yy + 0.52, w: cw - 0.35, h: ch - 0.58, fontSize: 10, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "top" });
    });
    srcNote(s, "Cobre os 4 itens do desafio: ficha técnica · conservação, preparo e administração · como as vacinas funcionam · orientação ao cidadão.", theme.primary, 4.95);
    addFooter(s, n);
  }

  // ---------- 9. PROTÓTIPO / DEMO (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "Protótipo");
    let y = addHeadline(s, "Pergunta real, resposta do manual: em linguagem de profissional e de paciente.", 26, theme.text_dark, 0.7);
    y += 0.2;
    const ph = 5.25 - y;
    // placeholder
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y, w: 3.6, h: ph, fill: { color: "E3EEF8" }, line: { color: "7A8E9B", width: 1.25, dashType: "dash" } });
    s.addImage({ data: I.camera, x: 2.2, y: y + ph / 2 - 0.55, w: 0.6, h: 0.6 });
    s.addText("[Inserir print do protótipo aqui]", { x: 0.8, y: y + ph / 2 + 0.12, w: 3.4, h: 0.35, fontSize: 12, color: "3D5566", align: "center", fontFace: theme.font_body, margin: 0 });
    s.addText("Next.js · Supabase pgvector · Gemini", { x: 0.8, y: y + ph - 0.38, w: 3.4, h: 0.28, fontSize: 9, color: "3D5566", align: "center", fontFace: theme.font_body, margin: 0, italic: true });
    // chat example
    const rx = 4.5, rw = 4.8;
    let cy = y;
    s.addShape(pres.shapes.RECTANGLE, { x: rx + 1.0, y: cy, w: rw - 1.0, h: 0.42, fill: { color: theme.primary } });
    s.addText("Posso aplicar tríplice viral em gestante?", { x: rx + 1.12, y: cy, w: rw - 1.2, h: 0.42, fontSize: 11.5, color: "FFFFFF", bold: true, fontFace: theme.font_body, margin: 0, valign: "middle" });
    cy += 0.52;
    const profH = 1.42;
    s.addShape(pres.shapes.RECTANGLE, { x: rx, y: cy, w: rw, h: profH, fill: { color: "FFFFFF" }, shadow: makeShadow() });
    s.addShape(pres.shapes.RECTANGLE, { x: rx, y: cy, w: 0.07, h: profH, fill: { color: theme.secondary } });
    s.addText([
      { text: "Modo Profissional", options: { bold: true, color: theme.secondary, fontSize: 8, breakLine: true } },
      { text: "Não. A gestação é contraindicação da vacina SCR (tríplice viral). Se ela for aplicada sem querer, não há indicação de interromper a gravidez: acompanhe a gestante no pré-natal e depois do parto.", options: { fontSize: 10.5 } },
    ], { x: rx + 0.2, y: cy + 0.06, w: rw - 0.3, h: profH - 0.42, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "top" });
    s.addShape(pres.shapes.RECTANGLE, { x: rx + 0.2, y: cy + profH - 0.33, w: rw - 0.35, h: 0.24, fill: { color: "E3EEF8" } });
    s.addText("Manual de Normas e Procedimentos para Vacinação (MS, 2024) · seção 12.2.12 · p. 204", { x: rx + 0.25, y: cy + profH - 0.33, w: rw - 0.4, h: 0.24, fontSize: 8.5, bold: true, color: theme.primary, fontFace: theme.font_body, margin: 0, valign: "middle" });
    cy += profH + 0.12;
    const patH = 5.25 - cy;
    s.addShape(pres.shapes.RECTANGLE, { x: rx, y: cy, w: rw, h: patH, fill: { color: "FFFFFF" }, shadow: makeShadow() });
    s.addShape(pres.shapes.RECTANGLE, { x: rx, y: cy, w: 0.07, h: patH, fill: { color: theme.primary } });
    s.addText([
      { text: "Modo Paciente, nível simples, com áudio", options: { bold: true, color: theme.primary, fontSize: 8, breakLine: true } },
      { text: "Grávidas não tomam esta vacina. Ela protege contra sarampo, caxumba e rubéola. Vamos combinar com você o momento certo de tomar.", options: { fontSize: 11, breakLine: true } },
      { text: "Mesma fonte da resposta profissional, com pictogramas, leitura em voz alta e 3 níveis de linguagem.", options: { fontSize: 9, italic: true, color: theme.text_muted } },
    ], { x: rx + 0.2, y: cy + 0.06, w: rw - 0.3, h: patH - 0.12, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "top" });
    addFooter(s, n);
  }

  // ---------- 10. DIFERENCIAL (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "Por que o VacinAI");
    let y = addHeadline(s, "Chatbots genéricos respondem tudo. O VacinAI responde só o que o manual diz.", 26, theme.text_dark, 0.7);
    y += 0.2;
    const rows = [
      [I.times, "IA genérica:", " responde com fluência, mas sem fonte, e pode inventar."],
      [I.times, "Busca no PDF:", " acha a fonte certa, mas é lenta e técnica demais para o paciente."],
      [I.check, "VacinAI:", " usa uma fonte única e oficial, cita seção e página, diz “não consta” quando não sabe e traduz a resposta para o paciente."],
    ];
    const rowH = 0.42, compH = rows.length * rowH + 0.2;
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y, w: 8.6, h: compH, fill: { color: "FFFFFF" }, shadow: makeShadow() });
    rows.forEach((r, i) => {
      const ry = y + 0.1 + i * rowH;
      s.addImage({ data: r[0], x: 0.95, y: ry + 0.09, w: 0.24, h: 0.24 });
      s.addText([{ text: r[1], options: { bold: true, color: theme.primary } }, { text: r[2] }], { x: 1.32, y: ry, w: 7.8, h: rowH, fontSize: 12, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "middle" });
    });
    y += compH + 0.2;
    const dH = 5.25 - y;
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y, w: 8.6, h: dH, fill: { color: theme.primary } });
    s.addImage({ data: I.shield, x: 0.95, y: y + 0.22, w: 0.5, h: 0.5 });
    s.addText([
      { text: "Feito para quem converte: o profissional de saúde.", options: { bold: true, color: theme.accent, breakLine: true } },
      { text: "Ele já está diante do paciente, e a recomendação dele é um dos motores mais consistentes da adesão (Lin et al., 2021). O VacinAI não prescreve nem substitui o julgamento clínico, não usa dados pessoais no MVP e não é produto oficial do Ministério da Saúde.", options: {} },
    ], { x: 1.65, y: y + 0.12, w: 7.45, h: dH - 0.24, fontSize: 12, color: "D5DEE4", fontFace: theme.font_body, margin: 0, valign: "middle", paraSpaceAfter: 4 });
    addFooter(s, n);
  }

  // ---------- 11. POR QUE AGORA (dark) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_dark };
    s.addText("Por que agora", { x: 0.7, y: 0.3, w: 8, h: 0.25, fontSize: 9, color: theme.accent, fontFace: theme.font_body, bold: true, margin: 0 });
    let y = addHeadline(s, "A desinformação ganhou rosto de médico, e o sarampo voltou às Américas.", 28, theme.text_light, 0.65);
    y += 0.2;
    const cards = [
      [I.robot, "Set/2026 · deepfakes de saúde", "O governo notifica o YouTube por “médicos” criados por IA. O Saúde com Ciência (MS) identificou 97 perfis assim no 1º semestre. A BBC achou 29 canais com mais de 70 milhões de views."],
      [I.virus, "Nov/2025 · sarampo nas Américas", "A região perde o status de livre do sarampo, e em 2026 Bolívia, México e EUA também perdem. O Brasil, recertificado em 2024, mantém o seu, mas já tem 70 casos em 2026, ligados a vírus importado."],
      [I.bolt, "2024–2026 · a tecnologia ficou pronta", "A IA generativa com RAG permite, em 1–2 dias de hackathon, um assistente que cita a fonte, construído sobre o manual revisado em 2024."],
    ];
    const gap = 0.14, ch = (5.25 - y - gap * 2) / 3;
    cards.forEach((c, i) => {
      const yy = y + i * (ch + gap);
      s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y: yy, w: 8.6, h: ch, fill: { color: theme.primary } });
      s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y: yy, w: 0.07, h: ch, fill: { color: theme.accent } });
      s.addImage({ data: c[0], x: 0.98, y: yy + ch / 2 - 0.22, w: 0.44, h: 0.44 });
      s.addText([
        { text: c[1], options: { bold: true, color: theme.accent, breakLine: true } },
        { text: c[2], options: { color: "FFFFFF" } },
      ], { x: 1.65, y: yy + 0.05, w: 7.5, h: ch - 0.1, fontSize: 11.5, fontFace: theme.font_body, margin: 0, valign: "middle" });
    });
    addFooter(s, n, true);
  }

  // ---------- 12. IMPACTO ESPERADO (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "Impacto esperado");
    let y = addHeadline(s, "Do profissional ao paciente, e do paciente à cobertura.", 28, theme.text_dark, 0.7);
    y += 0.2;
    const m = [
      ["100%", "das respostas com seção e página, ou com o aviso “não consta no manual”"],
      ["< 30 s", "da dúvida à resposta citada, durante o atendimento"],
      ["3 níveis", "de linguagem, com pictogramas e voz, para cada orientação"],
      ["↑ 2ª dose", "retorno agendado e sinais de alarme ficam na tela do paciente"],
      ["↓ perdas", "menos oportunidades perdidas de vacinação com a checagem da carteira"],
      ["V2", "conversas com pacientes hesitantes ensaiadas no Coach antes do atendimento"],
    ];
    const gapX = 0.18, gapY = 0.15, cw = (8.6 - gapX * 2) / 3, ch = (4.6 - y - gapY) / 2;
    m.forEach((c, i) => {
      const x = 0.7 + (i % 3) * (cw + gapX), yy = y + Math.floor(i / 3) * (ch + gapY);
      s.addShape(pres.shapes.RECTANGLE, { x, y: yy, w: cw, h: ch, fill: { color: "FFFFFF" }, shadow: makeShadow() });
      s.addShape(pres.shapes.RECTANGLE, { x, y: yy, w: cw, h: 0.06, fill: { color: theme.secondary } });
      s.addText(c[0], { x: x + 0.15, y: yy + 0.14, w: cw - 0.3, h: 0.45, fontSize: 22, bold: true, color: theme.primary, fontFace: theme.font_header, margin: 0, align: "center" });
      s.addText(c[1], { x: x + 0.15, y: yy + 0.62, w: cw - 0.3, h: ch - 0.7, fontSize: 11, color: theme.text_dark, fontFace: theme.font_body, margin: 0, align: "center", valign: "top" });
    });
    const by = 4.72;
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y: by, w: 8.6, h: 0.55, fill: { color: "E2F2E8" } });
    s.addText([
      { text: "Alcance potencial: ", options: { bold: true, color: theme.primary } },
      { text: "mais de 3 milhões de profissionais de enfermagem (Cofen, 2026) e mais de 300 mil ACS/ACE qualificados (MS, 2025). " },
      { text: "Os números acima são metas a validar no piloto, não resultados.", options: { italic: true, color: theme.text_muted } },
    ], { x: 0.9, y: by, w: 8.3, h: 0.55, fontSize: 10.5, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "middle" });
    addFooter(s, n);
  }

  // ---------- 13. ROADMAP (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "Roadmap");
    let y = addHeadline(s, "Do hackathon à UBS: quatro passos.", 30, theme.text_dark, 0.7);
    y += 0.2;
    const steps = [
      ["MVP · hackathon (1–2 dias)", "RAG do manual, Modo Profissional, Modo Paciente e carteira simulada (mock)."],
      ["Piloto em UBS", "Testes com enfermeiros e ACS para medir tempo de resposta, acerto das citações e compreensão do paciente."],
      ["Carteira real", "Integração com a RNDS e o Meu SUS Digital, mediante autorização e conforme a LGPD."],
      ["V2 · Coach anti-fake news", "Entrevista motivacional e role-play para responder a crenças, boatos e deepfakes."],
    ];
    const gap = 0.12, ch = (5.25 - y - gap * 3) / 4;
    steps.forEach((st, i) => {
      const yy = y + i * (ch + gap);
      s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y: yy, w: 8.6, h: ch, fill: { color: "FFFFFF" }, shadow: makeShadow() });
      s.addShape(pres.shapes.RECTANGLE, { x: 0.85, y: yy + ch / 2 - 0.22, w: 0.44, h: 0.44, fill: { color: i === 3 ? theme.warn : theme.primary } });
      s.addText(String(i + 1), { x: 0.85, y: yy + ch / 2 - 0.22, w: 0.44, h: 0.44, fontSize: 14, bold: true, color: "FFFFFF", align: "center", valign: "middle", fontFace: theme.font_body, margin: 0 });
      s.addText([
        { text: st[0] + "  ", options: { bold: true, color: theme.primary } },
        { text: st[1], options: { color: theme.text_dark } },
      ], { x: 1.5, y: yy, w: 7.65, h: ch, fontSize: 12, fontFace: theme.font_body, margin: 0, valign: "middle" });
    });
    addFooter(s, n);
  }

  // ---------- 14. TIME (primary) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.primary };
    s.addText("Time", { x: 0.7, y: 0.3, w: 8, h: 0.25, fontSize: 9, color: "CFE0EA", fontFace: theme.font_body, bold: true, margin: 0 });
    let y = addHeadline(s, "Quem está construindo o VacinAI", 30, "FFFFFF", 0.65);
    s.addShape(pres.shapes.RECTANGLE, { x: 0.7, y: y + 0.08, w: 1.2, h: 0.05, fill: { color: theme.accent } });
    y += 0.4;
    const k = 4, gap = 0.25, cw = (8.6 - gap * (k - 1)) / k, ch = 4.55 - y;
    for (let i = 0; i < k; i++) {
      const x = 0.7 + i * (cw + gap);
      s.addShape(pres.shapes.RECTANGLE, { x, y, w: cw, h: ch, fill: { color: theme.bg_dark }, line: { color: "6F8796", width: 1, dashType: "dash" } });
      s.addImage({ data: I.userc, x: x + cw / 2 - 0.45, y: y + 0.25, w: 0.9, h: 0.9 });
      s.addText("[Nome]", { x: x + 0.1, y: y + 1.3, w: cw - 0.2, h: 0.32, fontSize: 14, bold: true, color: "FFFFFF", align: "center", fontFace: theme.font_header, margin: 0 });
      s.addText("[papel no time]\n[formação ou experiência]", { x: x + 0.1, y: y + 1.65, w: cw - 0.2, h: ch - 1.75, fontSize: 10.5, color: "CFE0EA", align: "center", fontFace: theme.font_body, margin: 0, valign: "top" });
    }
    s.addText("[Incluir foto do time aqui]  ·  [Por que este time: ex.: vivência em APS ou enfermagem, dados e produto]",
      { x: 0.7, y: 4.72, w: 8.6, h: 0.45, fontSize: 11, italic: true, color: "E6EEF2", align: "center", fontFace: theme.font_body, margin: 0, valign: "middle" });
    addFooter(s, n, true);
  }

  // ---------- 15. EM UMA FRASE (dark) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_dark };
    s.addImage({ data: I.gem, x: 4.6, y: 0.55, w: 0.8, h: 0.8 });
    s.addText("O SUS já pagou pela vacina. Falta entregar a confiança.", { x: 0.9, y: 1.5, w: 8.2, h: 1.1, fontSize: 32, bold: true, fontFace: theme.font_header, color: "FFFFFF", align: "center", valign: "middle", margin: 0 });
    s.addShape(pres.shapes.RECTANGLE, { x: 4.2, y: 2.8, w: 1.6, h: 0.04, fill: { color: theme.accent } });
    s.addText("O paciente não deixa de se vacinar por custo ou por falta de vacina. O gargalo é informação confiável, comunicação acessível e confiança, e quem converte é o profissional de saúde. O VacinAI dá a ele a fonte certa e as palavras certas.",
      { x: 1.2, y: 3.05, w: 7.6, h: 1.6, fontSize: 16, color: "D5DEE4", fontFace: theme.font_body, align: "center", valign: "top", margin: 0 });
    addFooter(s, n, true);
  }

  // ---------- 16. CTA (dark) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_dark };
    s.addShape(pres.shapes.RECTANGLE, { x: 0, y: 0, w: 10, h: 0.08, fill: { color: theme.accent } });
    s.addText("Queremos testar o VacinAI com enfermeiros e ACS de verdade. Vamos conversar?", { x: 0.5, y: 1.0, w: 9, h: 1.9, fontSize: 32, bold: true, fontFace: theme.font_header, color: "FFFFFF", align: "center", valign: "middle", margin: 0 });
    s.addImage({ data: I.mail, x: 4.65, y: 3.15, w: 0.7, h: 0.7 });
    s.addText("[e-mail do time]  ·  [link do protótipo]", { x: 1, y: 3.95, w: 8, h: 0.4, fontSize: 18, color: "CFE0EA", fontFace: theme.font_body, align: "center", margin: 0 });
    s.addText("Projeto independente criado no hackathon Desafio Empreende com IA. Não é produto oficial do SUS nem do Ministério da Saúde.", { x: 1, y: 4.6, w: 8, h: 0.4, fontSize: 10, italic: true, color: "A9BCC8", fontFace: theme.font_body, align: "center", margin: 0 });
    addFooter(s, n, true);
  }

  // ---------- 17. FONTES (light) ----------
  {
    const s = pres.addSlide(); n++; s.background = { color: theme.bg_light };
    addSectionLabel(s, "Fontes");
    addHeadline(s, "Todo número deste deck tem fonte", 24, theme.text_dark, 0.62);
    const left = [
      "Ministério da Saúde. Manual de Normas e Procedimentos para Vacinação, 2ª ed. rev., 2024 (seç. 1.4.1, p. 22; seç. 12.2.12, p. 203–204).",
      "TCU, auditoria de cobertura vacinal em menores de 1 ano, 2015–2021 (via O Sul, 2022). osul.com.br/tribunal-de-contas-da-uniao-constata-queda...",
      "Ministério da Saúde. Recertificação do sarampo, 12/11/2024; Brasil mantém eliminação, 17/11/2026. gov.br/saude",
      "Painel de coberturas, MS: só BCG e hepatite B na meta em 2025, dados preliminares (via Acessa.com, jan/2026).",
      "Ministério da Saúde. Crianças dose zero (estimativas da OMS), ago/2026. gov.br/saude/.../2026/agosto",
      "Agência Brasil. Américas perdem a certificação de eliminação do sarampo, nov/2025. agenciabrasil.ebc.com.br",
    ];
    const right = [
      "SBIm/Avaaz/Ibope. As Fake News estão nos deixando doentes?, set/2019 (via Câmara dos Deputados, fev/2020). camara.leg.br/noticias/638686",
      "UNICEF Brasil. Situação Mundial da Infância 2023, comunicado de 20/04/2023. unicef.org/brazil",
      "Sou Ciência/Unifesp e Instituto Ideia, fev–mar/2026, 1.500 entrevistas (via CNN Brasil, 28/05/2026).",
      "Lin C. et al. Healthcare Providers’ Vaccine Perceptions, Hesitancy, and Recommendation to Patients. Vaccines 9(7):713, 2021.",
      "OPAS/OMS. Dez ameaças à saúde em 2019 (hesitação vacinal). paho.org",
      "Ministério da Saúde. Governo notifica Google sobre falsos médicos de IA, 08/09/2026; BBC News Brasil (via A Gazeta, 2026). Cofen, 2026; MS, Mais Saúde com Agente, dez/2025.",
    ];
    const opts = (x) => ({ x, y: 1.25, w: 4.2, h: 3.8, fontSize: 9.5, color: theme.text_dark, fontFace: theme.font_body, margin: 0, valign: "top", paraSpaceAfter: 7 });
    s.addText(left.map((t, i) => ({ text: (i + 1) + ". " + t, options: { breakLine: i < left.length - 1 } })), opts(0.7));
    s.addText(right.map((t, i) => ({ text: (i + 7) + ". " + t, options: { breakLine: i < right.length - 1 } })), opts(5.1));
    srcNote(s, "URLs completas, anos e ressalvas em pitch/pesquisa-fontes.md. Persona ilustrativa. Metas de impacto ainda não validadas.", theme.text_muted, 5.12);
    addFooter(s, n);
  }

  await pres.writeFile({ fileName: outputPath });
  console.log("Deck saved: " + outputPath + " (" + n + " slides)");
})().catch(e => { console.error(e); process.exit(1); });
