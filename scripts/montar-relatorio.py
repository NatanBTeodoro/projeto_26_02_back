import html
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def ler_suites(origem: Path):
    suites = []
    if not origem.exists():
        return suites
    for arquivo in sorted(origem.glob("TEST-*.xml")):
        raiz = ET.parse(arquivo).getroot()
        casos = []
        for caso in raiz.findall("testcase"):
            falha = caso.find("failure")
            erro = caso.find("error")
            pulo = caso.find("skipped")
            if falha is not None:
                estado = "falha"
                detalhe = (falha.get("message") or falha.text or "").strip()
            elif erro is not None:
                estado = "erro"
                detalhe = (erro.get("message") or erro.text or "").strip()
            elif pulo is not None:
                estado = "pulado"
                detalhe = (pulo.get("message") or "").strip()
            else:
                estado = "passou"
                detalhe = ""
            casos.append({
                "nome": caso.get("name") or "",
                "classe": caso.get("classname") or raiz.get("name") or arquivo.stem,
                "tempo": caso.get("time") or "0",
                "estado": estado,
                "detalhe": detalhe,
            })
        suites.append({
            "nome": raiz.get("name") or arquivo.stem,
            "testes": int(raiz.get("tests") or len(casos)),
            "falhas": int(raiz.get("failures") or 0),
            "erros": int(raiz.get("errors") or 0),
            "pulados": int(raiz.get("skipped") or 0),
            "tempo": raiz.get("time") or "0",
            "casos": casos,
        })
    return suites


def montar(suites):
    total = sum(suite["testes"] for suite in suites)
    falhas = sum(suite["falhas"] for suite in suites)
    erros = sum(suite["erros"] for suite in suites)
    pulados = sum(suite["pulados"] for suite in suites)
    passou = total - falhas - erros - pulados
    return total, passou, falhas, erros, pulados


def pagina(suites, total, passou, falhas, erros, pulados):
    linhas = []
    for suite in suites:
        for caso in suite["casos"]:
            detalhe = f"<br><small>{html.escape(caso['detalhe'])}</small>" if caso["detalhe"] else ""
            linhas.append(
                "<tr>"
                f"<td>{html.escape(caso['classe'])}</td>"
                f"<td>{html.escape(caso['nome'])}</td>"
                f"<td class=\"{caso['estado']}\">{caso['estado']}</td>"
                f"<td>{html.escape(caso['tempo'])}s{detalhe}</td>"
                "</tr>"
            )
    corpo = "\n".join(linhas) or "<tr><td colspan=\"4\">Nenhum teste foi encontrado.</td></tr>"
    situacao = "falhou" if falhas or erros or total == 0 else "passou"
    return f"""<!DOCTYPE html>
<html lang="pt-BR">
<head>
  <meta charset="utf-8">
  <title>Relatório de testes</title>
  <style>
    body {{ font-family: Georgia, serif; margin: 2rem auto; max-width: 960px; color: #1c1917; }}
    a {{ color: #9a3412; }}
    table {{ width: 100%; border-collapse: collapse; }}
    th, td {{ text-align: left; border-bottom: 1px solid #e7e5e4; padding: 0.4rem; vertical-align: top; }}
    .passou {{ color: #166534; }}
    .falha, .erro {{ color: #991b1b; }}
    .pulado {{ color: #92400e; }}
    .cartoes {{ display: flex; gap: 1rem; flex-wrap: wrap; }}
    .cartoes div {{ border: 1px solid #e7e5e4; padding: 0.8rem 1rem; min-width: 7rem; }}
  </style>
</head>
<body>
  <h1>Relatório de testes</h1>
  <p>A suíte {situacao}. O deploy da API no Render só segue quando esta suíte passa. A cobertura abre em <a href="cobertura/index.html">cobertura/index.html</a>.</p>
  <div class="cartoes">
    <div><strong>{total}</strong><br>testes</div>
    <div><strong>{passou}</strong><br>passaram</div>
    <div><strong>{falhas}</strong><br>falhas</div>
    <div><strong>{erros}</strong><br>erros</div>
    <div><strong>{pulados}</strong><br>pulados</div>
  </div>
  <table>
    <thead><tr><th>Classe</th><th>Teste</th><th>Resultado</th><th>Tempo</th></tr></thead>
    <tbody>
      {corpo}
    </tbody>
  </table>
</body>
</html>
"""


def resumo(total, passou, falhas, erros, pulados):
    destino = os.environ.get("GITHUB_STEP_SUMMARY")
    if not destino:
        return
    texto = (
        "## Relatório de testes\n\n"
        f"- Testes: {total}\n"
        f"- Passaram: {passou}\n"
        f"- Falhas: {falhas}\n"
        f"- Erros: {erros}\n"
        f"- Pulados: {pulados}\n"
    )
    with open(destino, "a", encoding="utf-8") as arquivo:
        arquivo.write(texto)


def main():
    origem = Path(sys.argv[1] if len(sys.argv) > 1 else "target/surefire-reports")
    destino = Path(sys.argv[2] if len(sys.argv) > 2 else "relatorio")
    suites = ler_suites(origem)
    total, passou, falhas, erros, pulados = montar(suites)
    destino.mkdir(parents=True, exist_ok=True)
    (destino / "cobertura").mkdir(exist_ok=True)
    (destino / "index.html").write_text(
        pagina(suites, total, passou, falhas, erros, pulados),
        encoding="utf-8",
    )
    resumo(total, passou, falhas, erros, pulados)
    print(f"{total} testes, {falhas} falhas, {erros} erros")


if __name__ == "__main__":
    main()
