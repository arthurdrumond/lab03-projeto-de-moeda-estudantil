# Registro de Contribuição — Sprint 1 (Release 3) (Lab 03 - Moeda Estudantil)

**Integrante:** Arthur Drumond

---

## Atividades Desenvolvidas na Sprint 1 (Release 3)

**Contribuição:** Preparação do projeto e deploy em nuvem do backend no Render (com PostgreSQL) e do frontend na Vercel, configuração do envio real de e-mails pelo Brevo e elaboração dos diagramas UML de Comunicação e de Implantação.

### Detalhamento das Entregas

1. **Deploy do backend no Render:**
   * Criação do `Dockerfile` com build em dois estágios: compilação com Maven (`maven:3.9-eclipse-temurin-21`) e execução com JRE (`eclipse-temurin:21-jre`).
   * Ajuste das opções da JVM (`MaxRAMPercentage`, `SerialGC`) para caber nos 512 MB do plano gratuito do Render.
   * Criação do `.dockerignore`, removendo frontend, documentação e artefatos locais do contexto de build.
   * Criação do Blueprint `render.yaml`, que provisiona o serviço web (Docker) e o banco PostgreSQL gerenciado, injetando automaticamente as credenciais do banco (`PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`, `PGPASSWORD`) no backend.
   * Uso da porta fornecida pela plataforma (`server.port=${PORT:8080}`).

2. **Migração do banco para PostgreSQL em produção:**
   * Inclusão do driver `org.postgresql:postgresql` no `pom.xml`.
   * Criação do perfil `prod` (`application-prod.properties`), ativado pelo `Dockerfile`, com conexão ao PostgreSQL, pool de conexões reduzido e console H2 e log de SQL desativados.
   * Remoção do dialeto H2 fixo, permitindo que o Hibernate detecte o banco automaticamente.
   * Manutenção do H2 em arquivo como padrão para execução local, sem alterar o fluxo de desenvolvimento.
   * Motivação: o sistema de arquivos dos serviços em nuvem é apagado a cada novo deploy, o que faria o banco H2 perder todos os dados.

3. **Configuração de CORS:**
   * Criação de `CorsConfig`, liberando as origens definidas na variável `CORS_ALLOWED_ORIGINS`.
   * Suporte a múltiplas origens separadas por vírgula e a curingas, permitindo liberar o domínio de produção e os deploys de preview da Vercel.

4. **Deploy do frontend na Vercel:**
   * Leitura da URL do backend pela variável `VITE_API_URL` em `frontend/src/api.js`, mantendo o proxy `/api` do Vite em desenvolvimento.
   * Criação de `frontend/vercel.json` (preset Vite e reescrita para a SPA) e de `frontend/.env.example`.
   * Publicação em `https://lab03-projeto-de-moeda-estudantil.vercel.app`, conectada ao backend no Render.

5. **Envio real de e-mails com Brevo:**
   * Substituição do sandbox do Mailtrap, que não entrega e-mails a caixas reais, pelo SMTP do Brevo na porta `2525`, evitando as portas SMTP padrão, que podem ser bloqueadas no plano gratuito do Render.
   * Criação da propriedade `app.mail.from` (`MAIL_FROM`) para separar o remetente verificado do login SMTP.
   * Remoção da chave SMTP do código-fonte; a chave é informada apenas na variável `MAIL_PASSWORD` do Render.
   * Atualização dos e-mails dos professores e da empresa parceira do seed para caixas de teste do YOPmail, evitando o envio para endereços reais de instituições.

6. **Modelagem UML:**
   * **Diagrama de Comunicação (`docs/diagramas/diagrama-de-comunicacao.png`):** troca de mensagens numeradas do caso de uso de resgate de vantagem com QR Code (US05), envolvendo `:Aluno`, `:MoedaController`, `:MoedaService`, `:TransacaoRepository`, `:QrCodeService`, `:EmailService` e `:EmpresaParceira`.
   * **Diagrama de Implantação (`docs/diagramas/diagrama-de-implantacao.png`):** topologia em nuvem do sistema, com o navegador do usuário, o frontend na Vercel, a API Spring Boot no Render, o PostgreSQL gerenciado do Render e o servidor SMTP externo, indicando os protocolos de comunicação entre os nós.

7. **Documentação e validação:**
   * Inclusão da seção "Deploy" no `README.md`, com o passo a passo do Render e da Vercel.
   * Verificação do build do backend com `./mvnw package` e do frontend com `npm run build`.
   * Testes de CORS, porta dinâmica e envio de e-mail pelo Brevo antes do deploy.
   * Validação do sistema publicado, incluindo a resposta do backend no Render às requisições do domínio da Vercel.

---
