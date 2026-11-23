# Registro de Contribuições — Sprint 3 (Lab 04)

**Integrante:** Henrique Leite Najar  
**Projeto:** Sistema de Moeda Estudantil (`Moeda+`) — PUC Minas  

---

## 1. Resumo das Entregas

Nesta sprint final, foram concluídas a integração completa do fluxo de troca de vantagens (fechamento do ciclo da moeda estudantil) com envio duplo de notificações via SMTP e a modelagem do **Diagrama de Sequência Geral** integrando todos os fluxos ponta a ponta do sistema.

---

## 2. Alterações e Implementações no Código

### 2.1. Fechamento do Ciclo: Troca de Vantagens e Código Único (`MoedaService.java` e `ResgateVantagem.java`)
* **Validação e Ordem Transacional (`MoedaService.resgatar`):** Garantia da sequência atômica sob `@Transactional`: validação de saldo suficiente do aluno em relação ao custo da vantagem, débito imediato do saldo, geração de código único (`CUPOM-XXXXXXXX`), persistência da transação (`ResgateVantagem`) e disparo das notificações.
* **Integridade do Código Único (`ResgateVantagem.java`):** Remoção do método auxiliar redundante `gerarCodigo()` na entidade JPA para centralizar a geração do código exclusivamente na camada de serviço, assegurando que o mesmo identificador seja persistido no banco (`unique = true`) e compartilhado nos dois e-mails enviados.
* **Exposição de Endpoint (`MoedaController.java`):** Validação do endpoint `POST /moedas/resgatar` retornando o objeto `ResgateVantagem` completo com o código do cupom gerado.

### 2.2. Serviço de E-mail Genérico e Resiliente (`EmailService.java` e `application.properties`)
* **Disparo Duplo na Troca de Vantagens:** Utilização do mesmo código de cupom (`resgate.getCodigoCupom()`) nos métodos `enviarCupomAluno` (envio do voucher ao estudante) e `enviarCupomParceiro` (envio de conferência à empresa parceira), viabilizando a validação presencial.
* **Remetente Dinâmico via Variáveis de Ambiente:** Injeção de `@Value("${spring.mail.username}")` no construtor do `EmailService` para configurar dinamicamente o campo `From` (`mailMessage.setFrom(remetenteEmail)`), permitindo o envio real de e-mails para provedores externos (como Yopmail, Gmail e Outlook) sem credenciais fixas no código-fonte.
* **Processamento Assíncrono e Tolerância a Falhas:** Execução dos disparos em fila sequencial em segundo plano (`Executors.newSingleThreadExecutor()`) com controle de intervalo e *fallback* detalhado em log, evitando bloqueios na interface do usuário ou *rollback* transacional em caso de indisponibilidade/limite de taxa do servidor SMTP.

### 2.3. Ajustes de Interface e Tratamento de Erros no Front-end (`App.jsx` e `api.js`)
* **Feedback Imediato do Cupom (`App.jsx`):** Atualização do modal e da notificação de sucesso de resgate (`RedeemModal`) para exibir o código do cupom (`resgate.codigoCupom`) imediatamente após a confirmação, além de atualizar o saldo e o extrato do aluno.
* **Exibição de Mensagens de Validação (`api.js`):** Ajuste na função `responseMessage` para priorizar o campo `mensagem` retornado pelo `GlobalExceptionHandler`, exibindo ao usuário o motivo exato de erros de negócio (como saldo insuficiente no resgate).

---

## 3. Modelagem UML — Diagrama de Sequência Geral

* **Arquivo / Artefato:** `docs/diagramas/sequencia/diagrama-de-sequencia-geral.png` (código-fonte em PlantUML).
* **Escopo Modelado:** Consolidação macro do ciclo completo da moeda estudantil organizado em 4 blocos sequenciais (`== Nome do Bloco ==`):
  1. **Crédito Semestral e Reconhecimento de Mérito:** Distribuição semestral de 1.000 moedas aos professores, envio de moedas aos alunos e disparo duplo de e-mails (aluno e professor).
  2. **Cadastro de Vantagens no Catálogo:** Criação de benefícios e definição de custo em moedas pelas empresas parceiras.
  3. **Consulta de Extrato e Troca de Vantagens:** Consulta de saldo/histórico pelo aluno, validação de saldo, débito, geração do cupom único e envio de e-mails ao aluno e à empresa parceira.
  4. **Conferência Presencial da Vantagem:** Validação do código do cupom e baixa como utilizado pela empresa parceira.