# Registro de Contribuições — Sprint 1 (Release 4 / Lab 05)

**Integrante:** Henrique Leite Najar  
**Projeto:** Sistema de Moeda Estudantil (`Moeda+`) — PUC Minas  

---

## 1. Resumo das Entregas

Nesta sprint, foram implementadas a geração automática de **QR Code único** vinculado ao código textual do cupom de resgate, a integração de **envio multipart (HTML + imagem inline + anexo PNG)** nos e-mails enviados ao aluno e à empresa parceira, o refinamento das validações de vantagens e a elaboração dos diagramas UML de **Comunicação** e **Implantação** refletindo a arquitetura em nuvem.

---

## 2. Alterações e Implementações no Código

### 2.1. Dependências e Serviço de Geração de QR Code (`pom.xml` e `QrCodeService.java`)
* **Bibliotecas ZXing (`pom.xml`):** Inclusão das dependências `com.google.zxing:core` e `com.google.zxing:javase` (versão `3.5.3`) para codificação de matrizes bidimensionais em Java.
* **Gerador de Imagem PNG (`QrCodeService.java`):** Criação do serviço dedicado responsável por converter o identificador textual único do cupom (`CUPOM-XXXXXXXX`) em um array de bytes de imagem PNG (`260x260` pixels, codificação `UTF-8` e nível de correção de erro `M`).

### 2.2. Orquestração do Resgate e Consistência do QR Code (`MoedaService.java` e `VantagemService.java`)
* **Geração Única no Fluxo de Resgate (`MoedaService.resgatar`):** Injeção de `QrCodeService` no núcleo transacional (`@Transactional`). Após validar se a vantagem está ativa e se o aluno possui saldo suficiente, o sistema debita as moedas, gera o código único (`CUPOM-XXXXXXXX`), persiste o `ResgateVantagem` e gera o `byte[] qrCodePng` uma única vez a partir de `salvo.getCodigoCupom()`, repassando exatamente o mesmo array de bytes para os dois envios de e-mail.
* **Validação de Cadastro de Vantagens (`VantagemService.aplicar`):** Adição da verificação obrigatória para o campo `nome` da vantagem e higienização de strings com `.trim()` antes da persistência.

### 2.3. E-mail Multipart com QR Code Embutido e Anexado (`EmailService.java`)
* **Suporte a HTML e Anexos (`MimeMessageHelper`):** Evolução dos métodos `enviarCupomAluno` e `enviarCupomParceiro` para utilizar `MimeMessage` e `MimeMessageHelper` (UTF-8), recebendo diretamente os bytes do QR Code gerados no `MoedaService`.
* **Dupla Disponibilização Visual:** Inclusão do QR Code tanto embutido no corpo HTML do e-mail (`cid:qrcode-cupom`) quanto como arquivo anexo (`cupom-CUPOM-XXXXXXXX.png`), garantindo que o código escaneado na conferência presencial seja idêntico ao código textual exibido.
* **Compatibilidade de Remetente SMTP:** Ajuste no construtor do `EmailService` para validar se `spring.mail.username` contém `@`, utilizando um endereço padrão válido de exibição quando executado em ambientes sandbox (Mailtrap) ou o próprio endereço autenticado em provedores reais (Gmail/Outlook).

---

## 3. Modelagem UML (Comunicação e Implantação)

* **Diagrama de Comunicação (`docs/diagramas/comunicacao/diagrama-comunicacao-resgate.puml` / `.png`):** Representação estrutural da troca de mensagens numeradas hierarquicamente (`1`, `1.1`, `1.1.1` a `1.1.4.1`) para o caso de uso de resgate de vantagem (`US05`), evidenciando a interação entre `:Aluno`, `:MoedaController`, `:MoedaService`, `:TransacaoRepository`, `:QrCodeService`, `:EmailService` e `:EmpresaParceira`.
* **Diagrama de Implantação (`docs/diagramas/implantacao/diagrama-implantacao.puml` / `.png`):** Modelagem da topologia lógica de implantação em nuvem do sistema, detalhando os nós e protocolos de comunicação entre o dispositivo cliente (`Navegador Web`), hospedagem front-end (`Vercel Cloud`), servidor back-end (`Render Cloud`), banco de dados gerenciado (`PostgreSQL`) e serviço externo de mensageria (`Servidor SMTP`).