# MS-AV-03 · Sistema de gerenciamento de chamados

A triagem recebe um chamado técnico ou financeiro, grava a abertura no H2 e publica no tópico Kafka do setor. Cada setor mantém o atendimento em seu próprio banco. A mensagem contém somente `id`, `nomeCliente` e `descricao`.

## Executar

Use Java 17 ou superior, Maven 3.9 e Docker Compose. Na raiz do repositório, execute:

```sh
docker compose up -d
mvn clean package
java -jar config-server/target/config-server-1.0.0.jar
```

Quando o Config Server iniciar na porta 8888, rode cada serviço em um terminal separado, também na raiz:

```sh
java -jar ticket-service/target/ticket-service-1.0.0.jar
java -jar technical-service/target/technical-service-1.0.0.jar
java -jar financial-service/target/financial-service-1.0.0.jar
```

| Serviço | Porta | Rotas |
|---|---|---|
| Triagem | 8080 | `POST /api/chamados`, `GET /api/chamados`, `GET /api/chamados/{id}`, `GET /api/chamados/{id}/historico` |
| Técnico | 8081 | `GET /api/chamados/tecnico`, `GET` e `PUT /api/chamados/tecnico/{id}` |
| Financeiro | 8082 | `GET /api/chamados/financeiro`, `GET` e `PUT /api/chamados/financeiro/{id}` |

O Config Server serve os arquivos de `config-server/src/main/resources/config/`. Eles definem as portas, o acesso ao Kafka e os três bancos H2 em arquivo sob `dados/`. Para consultar a configuração da triagem, acesse `http://localhost:8888/ticket-service/default`.

## Abrir um chamado

```sh
curl -i http://localhost:8080/api/chamados \
  -H 'Content-Type: application/json' \
  -d '{"nomeCliente":"Ana","email":"ana@example.org","telefone":"11900000000","categoria":"TECNICO","descricao":"Sem sinal no roteador"}'
```

A resposta HTTP 201 traz o ID, o status `ABERTO` e a data de abertura. O histórico registra a abertura e, após a confirmação do Kafka, o encaminhamento para `chamado-tecnico` ou `chamado-financeiro`. A entrega é assíncrona. A triagem retoma envios pendentes após reiniciar. O consumidor reconhece o ID em caso de reentrega e preserva os dados já preenchidos.

## Reproduzir o teste funcional

Com Python 3.8+, os JARs compilados, um broker Kafka exclusivo com tópicos vazios na porta 9092 e as quatro portas dos serviços livres, execute:

```sh
python3 testes/funcional.py
```

O teste inicia os quatro serviços em uma pasta temporária, chama os dez endpoints, lê a mensagem diretamente de cada tópico e reinicia os serviços para conferir a persistência. Usa o Kafka do Compose por padrão. Para um Kafka instalado localmente, defina `KAFKA_HOME` com o caminho da instalação. O mesmo teste roda no GitHub Actions.
