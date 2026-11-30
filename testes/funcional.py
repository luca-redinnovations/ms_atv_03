"""Teste ponta a ponta com os quatro JARs e um broker Kafka exclusivo em localhost:9092."""
import json
import os
from pathlib import Path
import subprocess
import tempfile
import time
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
BASE = "/api/chamados"


def http(port, path, method="GET", body=None, expected=200):
    data = None if body is None else json.dumps(body).encode()
    req = Request(f"http://localhost:{port}{path}", data=data, method=method,
                  headers={"Content-Type": "application/json"})
    try:
        with urlopen(req, timeout=5) as resp:
            assert resp.status == expected, (path, resp.status, expected)
            return json.load(resp)
    except HTTPError as error:
        if error.code != expected:
            raise
        return None


def esperar(consulta):
    limite = time.monotonic() + 90
    while time.monotonic() < limite:
        try:
            resultado = consulta()
            if resultado:
                return resultado
        except (URLError, ConnectionError, TimeoutError):
            pass
        time.sleep(0.5)
    raise AssertionError(f"Tempo excedido esperando {consulta}")


def kafka(*args):
    binario = args[0] + ".sh"
    if "KAFKA_HOME" in os.environ:
        comando = [str(Path(os.environ["KAFKA_HOME"]) / "bin" / binario)]
    else:
        comando = ["docker", "compose", "exec", "-T", "kafka", "/opt/kafka/bin/" + binario]
    return subprocess.check_output(comando + list(args[1:]), cwd=ROOT, text=True, timeout=45)


def testar(pasta):
    processos = {}

    def iniciar(nome):
        jar = ROOT / nome / "target" / f"{nome}-1.0.0.jar"
        with (pasta / f"{nome}.log").open("a") as log:
            processos[nome] = subprocess.Popen(
                ["java", "-XX:ActiveProcessorCount=2", "-Xmx192m", "-jar", str(jar)],
                cwd=pasta, stdout=log, stderr=subprocess.STDOUT)

    def parar(nome):
        processo = processos.pop(nome)
        processo.terminate()
        try:
            processo.wait(timeout=15)
        except subprocess.TimeoutExpired:
            processo.kill()
            processo.wait()

    setores = [
        ("technical-service", "tecnico", {"tipoConexao": "FIBRA", "velocidadeContratada": 500,
         "velocidadeInformada": 45, "possuiSinal": False,
         "enderecoInstalacao": "Rua A, 10", "necessitaVisita": True}),
        ("financial-service", "financeiro", {"numeroFatura": "F-123", "valorFatura": 110.75,
         "dataVencimento": "2026-11-15", "dataPagamento": "2026-11-14", "formaPagamento": "PIX"}),
    ]
    try:
        iniciar("config-server")
        for port, nome in enumerate(["ticket-service", "technical-service", "financial-service"], 8080):
            config = esperar(lambda: http(8888, f"/{nome}/default"))
            props = config["propertySources"][0]["source"]
            assert str(props["server.port"]) == str(port)
            assert props["spring.datasource.url"].endswith("/" + nome.split("-")[0])
            assert "spring.kafka.bootstrap-servers" in props
            iniciar(nome)
        for port, rota in [(8080, BASE), (8081, BASE + "/tecnico"), (8082, BASE + "/financeiro")]:
            esperar(lambda: http(port, rota) == [])
        print("OK: Config Server e três bancos separados iniciados", flush=True)

        ids = []
        for port, (nome, setor, dados) in enumerate(setores, 8081):
            rota = BASE + "/" + setor
            pedido = {"nomeCliente": "Cliente " + setor, "email": "cliente@example.org",
                      "telefone": "11900000000", "categoria": setor.upper(),
                      "descricao": "Problema " + setor}
            chamado = http(8080, BASE, "POST", pedido, 201)
            id_ = chamado["id"]
            ids.append(id_)
            assert chamado == {**pedido, "id": id_, "status": "ABERTO", "dataAbertura": chamado["dataAbertura"]}
            assert chamado["dataAbertura"] and http(8080, f"{BASE}/{id_}") == chamado
            mensagem = {campo: chamado[campo] for campo in ("id", "nomeCliente", "descricao")}
            topico = "chamado-" + setor
            bruto = kafka("kafka-console-consumer", "--bootstrap-server", "localhost:9092",
                          "--topic", topico, "--from-beginning", "--max-messages", "1", "--timeout-ms", "30000")
            assert json.loads(bruto) == mensagem
            detalhe = esperar(lambda: http(port, f"{rota}/{id_}"))
            assert detalhe == {**mensagem, **dict.fromkeys(dados)}
            assert http(port, rota) == [detalhe]
            atualizado = http(port, f"{rota}/{id_}", "PUT", dados)
            assert atualizado == {**mensagem, **dados}
            assert http(port, f"{rota}/{id_}") == atualizado
            historico = esperar(lambda: (h if len(h := http(8080, f"{BASE}/{id_}/historico")) == 2 else None))
            assert [h["descricao"] for h in historico] == ["Chamado aberto", "Encaminhado para " + topico]
            assert historico[0]["dataHora"] <= historico[1]["dataHora"]
            parar(nome)
            iniciar(nome)
            assert esperar(lambda: http(port, f"{rota}/{id_}")) == atualizado
            print(f"OK: {setor}, mensagem Kafka exata, histórico, atualização e persistência após reinício", flush=True)
        assert ids[0] != ids[1]
        parar("ticket-service")
        iniciar("ticket-service")
        assert {c["id"] for c in esperar(lambda: http(8080, BASE))} == set(ids)
        assert len(http(8080, f"{BASE}/{ids[0]}/historico")) == 2
        http(8081, f"{BASE}/tecnico/{ids[1]}", expected=404)
        http(8082, f"{BASE}/financeiro/{ids[0]}", expected=404)
        http(8080, BASE, "POST", {**pedido, "categoria": "OUTRO"}, 400)
        http(8080, f"{BASE}/99999/historico", expected=404)
        print("OK: 10 endpoints, isolamento dos setores e categoria inválida", flush=True)
    except Exception:
        for log in sorted(pasta.glob("*.log")):
            print(log.name, log.read_text()[-4000:], flush=True)
        raise
    finally:
        for nome in list(processos):
            parar(nome)


if __name__ == "__main__":
    with tempfile.TemporaryDirectory() as pasta:
        testar(Path(pasta))
