package br.edu.pucminas.lab03_projeto_de_moeda_estudantil.service;

import br.edu.pucminas.lab03_projeto_de_moeda_estudantil.model.ResgateVantagem;
import br.edu.pucminas.lab03_projeto_de_moeda_estudantil.model.TransferenciaMoedas;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String remetenteEmail;
    private final ExecutorService emailExecutor = Executors.newSingleThreadExecutor();

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from:${spring.mail.username}}") String remetenteEmail) {
        this.mailSender = mailSender;
        this.remetenteEmail = (remetenteEmail != null && remetenteEmail.contains("@"))
                ? remetenteEmail
                : "noreply@moedaestudantil.pucminas.br";
    }

    /**
     * Template 1 (Aluno): Notificação de recebimento de moedas
     */
    public void notificarRecebimento(TransferenciaMoedas transferencia) {
        String destinatario = transferencia.getDestinatario().getEmail();
        String assunto = "Você recebeu moedas de reconhecimento!";
        String remetenteNome = transferencia.getRemetente() != null
                ? transferencia.getRemetente().getNome()
                : (transferencia.getEmpresaParceira() != null ? transferencia.getEmpresaParceira().getNome() : "Parceiro");

        String mensagem = String.format(
            "Olá %s,\n\nVocê recebeu %d moedas de %s.\nMotivo: %s\n\nSeu saldo de moedas foi atualizado com sucesso!",
            transferencia.getDestinatario().getNome(),
            transferencia.getValor(),
            remetenteNome,
            transferencia.getMotivo()
        );

        enviarEmailTexto(destinatario, assunto, mensagem);
    }

    /**
     * Template 2 (Professor): Confirmação de envio de moedas
     */
    public void notificarEnvioProfessor(TransferenciaMoedas transferencia) {
        if (transferencia.getRemetente() == null || transferencia.getRemetente().getEmail() == null) {
            return;
        }

        String destinatario = transferencia.getRemetente().getEmail();
        String assunto = "Confirmação de envio de moedas de reconhecimento";
        String mensagem = String.format(
            "Olá Professor(a) %s,\n\nSua transferência de %d moedas para o aluno %s foi realizada com sucesso!\nMotivo informado: %s\n\nSeu saldo atualizado é de %d moedas.",
            transferencia.getRemetente().getNome(),
            transferencia.getValor(),
            transferencia.getDestinatario().getNome(),
            transferencia.getMotivo(),
            transferencia.getRemetente().getSaldo()
        );

        enviarEmailTexto(destinatario, assunto, mensagem);
    }

    /**
     * US05 – Enviar cupom de resgate de vantagem com QR Code único para o Aluno
     */
    public void enviarCupomAluno(ResgateVantagem resgate, byte[] qrCodePng) {
        String destinatario = resgate.getResgatadoPor().getEmail();
        String codigoCupom = resgate.getCodigoCupom();
        String assunto = "Seu cupom de vantagem foi gerado — " + codigoCupom;
        String nomeEmpresa = resgate.getReferente().getEmpresaParceira() != null
                ? resgate.getReferente().getEmpresaParceira().getNome()
                : "Parceira";

        String textoLog = String.format(
            "Olá %s,\n\nVocê resgatou a vantagem '%s' oferecida pela empresa %s.\nCódigo do Cupom: %s\nValor descontado: %d moedas.\n\nApresente o QR Code em anexo ou este código na empresa parceira para realizar a troca presencial.",
            resgate.getResgatadoPor().getNome(),
            resgate.getReferente().getNome(),
            nomeEmpresa,
            codigoCupom,
            resgate.getValor()
        );

        String html = String.format("""
            <div style="font-family: Arial, sans-serif; color: #16302b; max-width: 520px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 16px;">
              <h2 style="color: #0d9488; margin-top: 0;">Cupom de Vantagem Gerado!</h2>
              <p>Olá <strong>%s</strong>,</p>
              <p>Você resgatou a vantagem <strong>%s</strong> oferecida pela empresa <strong>%s</strong>.</p>
              <p>Valor descontado: <strong>%d moedas</strong>.</p>
              <div style="background: #f0fdfa; border: 1px dashed #0d9488; border-radius: 12px; padding: 16px; text-align: center; margin: 20px 0;">
                <p style="margin: 0 0 8px 0; font-size: 12px; text-transform: uppercase; color: #0f766e;">Código para conferência</p>
                <p style="margin: 0 0 12px 0; font-size: 20px; font-weight: bold; letter-spacing: 1px;">%s</p>
                <img src="cid:qrcode-cupom" alt="QR Code do Cupom %s" width="200" height="200" style="display: block; margin: auto;" />
              </div>
              <p style="font-size: 13px; color: #475569;">Apresente este QR Code (também disponível em anexo) na empresa parceira para validar a troca presencial.</p>
            </div>
            """,
            resgate.getResgatadoPor().getNome(),
            resgate.getReferente().getNome(),
            nomeEmpresa,
            resgate.getValor(),
            codigoCupom,
            codigoCupom
        );

        enviarEmailComQrCode(destinatario, assunto, textoLog, html, codigoCupom, qrCodePng);
    }

    /**
     * US12 – Enviar conferência do cupom de resgate com mesmo QR Code para a Empresa Parceira
     */
    public void enviarCupomParceiro(ResgateVantagem resgate, byte[] qrCodePng) {
        if (resgate.getReferente().getEmpresaParceira() == null) {
            return;
        }

        String destinatario = resgate.getReferente().getEmpresaParceira().getEmail();
        String codigoCupom = resgate.getCodigoCupom();
        String assunto = "Novo resgate de vantagem realizado — Cupom " + codigoCupom;

        String textoLog = String.format(
            "Olá %s,\n\nO aluno %s (E-mail: %s) realizou o resgate da vantagem '%s'.\nCódigo do Cupom para conferência: %s\n\nValide este código ou escaneie o QR Code no momento da troca presencial.",
            resgate.getReferente().getEmpresaParceira().getNome(),
            resgate.getResgatadoPor().getNome(),
            resgate.getResgatadoPor().getEmail(),
            resgate.getReferente().getNome(),
            codigoCupom
        );

        String html = String.format("""
            <div style="font-family: Arial, sans-serif; color: #16302b; max-width: 520px; margin: auto; padding: 24px; border: 1px solid #e2e8f0; border-radius: 16px;">
              <h2 style="color: #0d9488; margin-top: 0;">Novo Resgate de Vantagem</h2>
              <p>Olá <strong>%s</strong>,</p>
              <p>O aluno <strong>%s</strong> (%s) resgatou a vantagem <strong>%s</strong>.</p>
              <div style="background: #f8fafc; border: 1px dashed #64748b; border-radius: 12px; padding: 16px; text-align: center; margin: 20px 0;">
                <p style="margin: 0 0 8px 0; font-size: 12px; text-transform: uppercase; color: #475569;">Código de Conferência</p>
                <p style="margin: 0 0 12px 0; font-size: 20px; font-weight: bold; letter-spacing: 1px;">%s</p>
                <img src="cid:qrcode-cupom" alt="QR Code do Cupom %s" width="200" height="200" style="display: block; margin: auto;" />
              </div>
              <p style="font-size: 13px; color: #475569;">Confira o código acima ou escaneie o QR Code apresentado pelo aluno no momento da troca presencial.</p>
            </div>
            """,
            resgate.getReferente().getEmpresaParceira().getNome(),
            resgate.getResgatadoPor().getNome(),
            resgate.getResgatadoPor().getEmail(),
            resgate.getReferente().getNome(),
            codigoCupom,
            codigoCupom
        );

        enviarEmailComQrCode(destinatario, assunto, textoLog, html, codigoCupom, qrCodePng);
    }

    private void enviarEmailTexto(String para, String assunto, String corpo) {
        emailExecutor.submit(() -> {
            try {
                SimpleMailMessage mailMessage = new SimpleMailMessage();
                mailMessage.setFrom(remetenteEmail);
                mailMessage.setTo(para);
                mailMessage.setSubject(assunto);
                mailMessage.setText(corpo);

                enviarComRetry(mailMessage);

                System.out.println("==================================================");
                System.out.println("[E-MAIL ENVIADO COM SUCESSO VIA SMTP]");
                System.out.println("Para: " + para);
                System.out.println("Assunto: " + assunto);
                System.out.println("Conteúdo:\n" + corpo);
                System.out.println("==================================================\n");

                Thread.sleep(10000);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                imprimirFallback(para, assunto, corpo, e.getMessage());
            }
        });
    }

    private void enviarEmailComQrCode(String para, String assunto, String textoLog, String html, String codigoCupom, byte[] qrCodePng) {
        emailExecutor.submit(() -> {
            try {
                MimeMessage mimeMessage = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
                helper.setFrom(remetenteEmail);
                helper.setTo(para);
                helper.setSubject(assunto);
                helper.setText(textoLog, html);

                ByteArrayResource qrResource = new ByteArrayResource(qrCodePng);
                helper.addInline("qrcode-cupom", qrResource, "image/png");
                helper.addAttachment("cupom-" + codigoCupom + ".png", qrResource, "image/png");

                enviarComRetry(mimeMessage);

                System.out.println("==================================================");
                System.out.println("[E-MAIL COM QR CODE ENVIADO VIA SMTP]");
                System.out.println("Para: " + para);
                System.out.println("Assunto: " + assunto);
                System.out.println("Cupom / QR Code: " + codigoCupom + " (" + qrCodePng.length + " bytes PNG)");
                System.out.println("Conteúdo:\n" + textoLog);
                System.out.println("==================================================\n");

                Thread.sleep(10000);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                imprimirFallback(para, assunto, textoLog + "\n[QR Code PNG: " + qrCodePng.length + " bytes]", e.getMessage());
            }
        });
    }

    private void enviarComRetry(Object message) throws Exception {
        try {
            if (message instanceof SimpleMailMessage simple) {
                mailSender.send(simple);
            } else if (message instanceof MimeMessage mime) {
                mailSender.send(mime);
            }
        } catch (Exception firstEx) {
            if (firstEx.getMessage() != null && firstEx.getMessage().contains("550")) {
                Thread.sleep(10000);
                if (message instanceof SimpleMailMessage simple) {
                    mailSender.send(simple);
                } else if (message instanceof MimeMessage mime) {
                    mailSender.send(mime);
                }
            } else {
                throw firstEx;
            }
        }
    }

    private void imprimirFallback(String para, String assunto, String corpo, String erro) {
        System.out.println("==================================================");
        System.out.println("[FALLBACK DE ENVIO DE E-MAIL]");
        System.out.println("Para: " + para);
        System.out.println("Assunto: " + assunto);
        System.out.println("Conteúdo:\n" + corpo);
        System.out.println("Info SMTP: " + erro);
        System.out.println("==================================================\n");
    }
}