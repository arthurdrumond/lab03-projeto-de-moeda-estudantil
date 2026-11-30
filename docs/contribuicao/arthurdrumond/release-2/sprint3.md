# Registro de Contribuição — Sprint 3 (Release 2) (Lab 03 - Moeda Estudantil)

**Integrante:** Arthur Drumond

---

## Atividades Desenvolvidas na Sprint 3 (Release 2)

**Contribuição:** Implementação da troca de vantagens pelo aluno, fechando o ciclo da moeda estudantil, e da lógica de envio de e-mails de notificação para os fluxos de transferência de moedas e de resgate de vantagens.

### Detalhamento das Entregas

1. **Troca de vantagens (`MoedaService.resgatar`):**
   * Implementação do fluxo de resgate sob `@Transactional`, garantindo que débito de saldo e registro da transação ocorram de forma atômica.
   * Validação de existência do aluno e da vantagem, com mensagens de erro descritivas quando algum dos identificadores não é encontrado.
   * Bloqueio do resgate de vantagens inativas (`vantagem.isAtiva()`).
   * Validação de saldo suficiente, informando ao aluno o saldo atual e o custo da vantagem quando o resgate não é possível.
   * Débito do custo da vantagem no saldo do aluno.
   * Geração de código de cupom único no formato `CUPOM-XXXXXXXX`, a partir de um `UUID`.
   * Persistência da transação `ResgateVantagem`, vinculando o aluno (`resgatadoPor`), a vantagem (`referente`), o valor e o código do cupom.
   * Exposição do fluxo pelo endpoint `POST /moedas/resgatar`, que recebe `alunoId` e `vantagemId` e retorna o resgate com o código do cupom.

2. **Troca de vantagens no frontend:**
   * Integração da tela do aluno com o endpoint de resgate por meio de `api.redeem` em `frontend/src/api.js`.
   * Exibição do código do cupom ao aluno logo após a confirmação do resgate.
   * Atualização do saldo e do extrato do aluno após a troca.
   * Exibição da mensagem de erro retornada pelo backend, como saldo insuficiente ou vantagem indisponível.

3. **Lógica de envio de e-mail (`EmailService`):**
   * Criação do serviço de e-mail com `JavaMailSender` (Spring Boot Starter Mail), configurado por variáveis de ambiente (`MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`) em `application.properties`.
   * **Transferência de moedas:** envio de e-mail ao aluno informando o recebimento das moedas, o remetente e o motivo (`notificarRecebimento`), e de e-mail de confirmação ao professor com o saldo atualizado (`notificarEnvioProfessor`).
   * **Resgate de vantagem:** envio do cupom ao aluno (`enviarCupomAluno`) e de um e-mail de conferência à empresa parceira (`enviarCupomParceiro`), ambos com o mesmo código de cupom, permitindo a validação presencial da troca.
   * Disparo dos e-mails a partir de `MoedaService.transferir` e `MoedaService.resgatar`, após a persistência da transação.

4. **Resiliência no envio:**
   * Envio assíncrono em uma fila de execução dedicada (`Executors.newSingleThreadExecutor()`), evitando que a resposta da API aguarde o servidor SMTP.
   * Intervalo entre os envios e nova tentativa automática quando o servidor SMTP retorna limite de taxa (código `550`).
   * *Fallback* em log com destinatário, assunto, conteúdo e erro SMTP quando o envio falha, sem desfazer a transação de negócio.

5. **Validação das entregas:**
   * Compilação do backend com `./mvnw package`.
   * Compilação do frontend com `cd frontend && npm run build`.
   * Verificação dos fluxos de transferência e resgate, conferindo o recebimento dos e-mails na caixa de entrada do servidor SMTP de testes.

---
