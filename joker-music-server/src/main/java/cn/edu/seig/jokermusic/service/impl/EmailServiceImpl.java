package cn.edu.seig.jokermusic.service.impl;

import cn.edu.seig.jokermusic.constant.MessageConstant;
import cn.edu.seig.jokermusic.enumeration.EmailCodePurpose;
import cn.edu.seig.jokermusic.service.EmailService;
import cn.edu.seig.jokermusic.util.RandomCodeUtil;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author sunpingli
 * @since 2025-01-09
 */
@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    @Autowired
    private JavaMailSenderImpl mailSender;

    @Value("${spring.mail.username}")
    private String from;

    /**
     * 发送邮件
     *
     * @param to      收件人地址
     * @param subject 邮件主题
     * @param content 邮件内容
     * @return 发送结果，包含是否成功
     */
    public boolean sendEmail(String to, String subject, String content) {
        if (from == null || from.isBlank() || from.endsWith("@example.com")) {
            log.warn("SMTP sender is not configured; email delivery is disabled");
            return false;
        }

        MimeMessage mimeMessage = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage);
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content);
            mailSender.send(mimeMessage);
            return true;
        } catch (MessagingException | MailException | IllegalArgumentException e) {
            log.error(MessageConstant.EMAIL_SEND_FAILED, e);
            return false;
        }
    }

    /**
     * 发送验证码邮件
     *
     * @param email 收件人地址
     * @param purpose 验证码用途
     * @return 邮件发送成功时返回验证码，否则返回 null
     */
    public String sendVerificationCodeEmail(String email, EmailCodePurpose purpose) {
        String verificationCode = RandomCodeUtil.generateRandomCode();
        String subject = "【Joker Music】" + purpose.getDescription() + "验证码";
        String content = "您正在进行Joker Music" + purpose.getDescription()
                + "，验证码为：" + verificationCode + "。验证码5分钟内有效，请勿向他人泄露。";
        boolean success = sendEmail(email, subject, content);
        if (success) {
            return verificationCode;
        } else {
            return null;
        }
    }
}
