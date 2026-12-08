package com.ruoyi.web.service;

/**
 * 忘记密码验证码发送通道
 *
 * 项目当前没有接入短信服务商，默认实现只把验证码写入服务端日志，
 * 用于本地/联调。上线前必须提供一个真实实现（短信或邮件），
 * 并把 app.password-reset.sms-provider 切换为该实现对应的值。
 *
 * @author edu
 */
public interface PasswordResetCodeSender
{
    /**
     * 发送验证码
     *
     * @param phone 手机号
     * @param code  6 位验证码
     */
    public void send(String phone, String code);
}
