package com.ruoyi.web.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import com.ruoyi.web.service.PasswordResetCodeSender;

/**
 * 开发/联调用的验证码发送通道
 *
 * 只写日志，不接任何外部服务。日志级别用 WARN，方便在服务器日志里找到；
 * 上线前请实现真实短信通道，并把 app.password-reset.sms-provider 改成对应值，
 * 本实现会自动失效。
 *
 * @author edu
 */
@Service
@ConditionalOnProperty(name = "app.password-reset.sms-provider", havingValue = "log", matchIfMissing = true)
public class LogPasswordResetCodeSender implements PasswordResetCodeSender
{
    private static final Logger log = LoggerFactory.getLogger(LogPasswordResetCodeSender.class);

    @Override
    public void send(String phone, String code)
    {
        // 不要在生产环境长期保留这行日志：验证码是可直接重置密码的凭证
        log.warn("【开发通道】忘记密码验证码 phone={}, code={}", phone, code);
    }
}
