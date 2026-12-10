package dev.minechase.core.rest.service;

import dev.minechase.core.rest.model.EmailToken;
import dev.minechase.core.rest.model.dto.AuthDtos;
import dev.minechase.core.rest.repository.EmailTokenRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    private final EmailTokenRepository repository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final TokenService tokenService;

    @Value("${app.mail.from}")
    private String from;

    @Value("${app.mail.name}")
    private String name;

    @Value("${app.mail.verificationLink}")
    private String verificationLink;

    public MailService(EmailTokenRepository repository, BCryptPasswordEncoder passwordEncoder, JavaMailSender mailSender, TokenService tokenService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.tokenService = tokenService;
    }

    public EmailToken createToken(AuthDtos.RegisterRequest request) {
        EmailToken token = new EmailToken(
                this.tokenService.generateEmailToken(request.email),
                request.username,
                request.email,
                this.passwordEncoder.encode(request.password)
        );

        return this.repository.save(token);
    }

    public EmailToken getTokenByToken(String token) {
        return this.repository.findByToken(token);
    }

    public void deleteToken(String token) {
        this.repository.deleteByToken(token);
    }

    public void sendVerificationEmail(EmailToken token) throws MessagingException {
        String subject = "Verify your email address";
        String verificationLink = this.verificationLink + token.getToken();
        String htmlContent = """
        <!DOCTYPE html>
        <html>
        <head><meta charset="UTF-8"><title>Verify your email</title></head>
        <body>
          <h1>Verify your email</h1>
          <p>Hi <strong>%s</strong>,</p>
          <p>Thank you for signing up for <strong>%s</strong>! Please verify your email by clicking below:</p>
          <p><a href="%s" style="background-color:#007bff;color:#fff;padding:10px 15px;text-decoration:none;border-radius:5px;">Verify Email</a></p>
          <p>If that doesn’t work, copy and paste this link into your browser: <br>%s</p>
        </body>
        </html>
        """.formatted(token.getUsername(), this.name, verificationLink, verificationLink);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(token.getEmail());
        helper.setSubject(subject);
        helper.setFrom(this.from);
        helper.setText(htmlContent, true);

        mailSender.send(message);
    }
}
