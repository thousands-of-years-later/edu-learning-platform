package com.ruoyi.web.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Date;
import java.util.HexFormat;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.ShiroUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.shiro.service.SysPasswordService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.web.domain.PasswordResetCode;
import com.ruoyi.web.mapper.PasswordResetCodeMapper;

/**
 * 忘记密码服务
 *
 * 流程：手机号申请验证码 -> 验证码 + 新密码重置。
 * 关键安全约束：
 *   1. 不能只凭手机号直接改密；
 *   2. 验证码 6 位、默认 10 分钟有效、一次性使用；
 *   3. 同一手机号 60 秒内不能重复发送，1 小时最多 5 次；
 *   4. 连续输错 5 次即作废，必须重新获取；
 *   5. 重置成功后吊销该用户全部 API Token，客户端必须重新登录。
 *
 * @author edu
 */
@Service
public class PasswordResetService
{
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    private static final SecureRandom RANDOM = new SecureRandom();

    /** 验证码有效期（秒） */
    @Value("${app.password-reset.code-expire-seconds:600}")
    private int codeExpireSeconds;

    /** 同一手机号两次发送的最小间隔（秒） */
    @Value("${app.password-reset.resend-interval-seconds:60}")
    private int resendIntervalSeconds;

    /** 最多输错次数 */
    @Value("${app.password-reset.max-attempts:5}")
    private int maxAttempts;

    /** 同一手机号 1 小时内最多申请次数 */
    @Value("${app.password-reset.max-per-hour:5}")
    private int maxPerHour;

    /** 摘要附加密钥，建议通过环境变量注入 */
    @Value("${app.password-reset.hash-secret:}")
    private String hashSecret;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private PasswordResetCodeMapper passwordResetCodeMapper;

    @Autowired
    private PasswordResetCodeSender passwordResetCodeSender;

    @Autowired
    private SysPasswordService passwordService;

    @Autowired
    private UserPasswordChangeService userPasswordChangeService;

    /**
     * 申请验证码
     *
     * 手机号未注册、账号停用或删除时返回 null，由控制器统一返回模糊提示，
     * 避免接口被用来枚举平台用户。
     *
     * @param phone 手机号
     * @param ip    请求 IP
     * @return 6 位验证码；手机号不可用时返回 null
     */
    @Transactional(rollbackFor = Exception.class)
    public String sendCode(String phone, String ip)
    {
        phone = StringUtils.trim(phone);
        checkPhone(phone);

        SysUser user = userService.selectUserByPhoneNumber(phone);
        if (user == null || !UserConstants.NORMAL.equals(user.getStatus())
                || !UserConstants.NORMAL.equals(user.getDelFlag()))
        {
            return null;
        }

        Date now = DateUtils.getNowDate();
        int recent = passwordResetCodeMapper.countRecent(phone, DateUtils.addHours(now, -1));
        if (maxPerHour > 0 && recent >= maxPerHour)
        {
            throw new ServiceException("验证码申请过于频繁，请稍后再试");
        }

        PasswordResetCode latest = passwordResetCodeMapper.selectLatestActive(phone);
        if (latest != null && latest.getCreateTime() != null
                && now.getTime() - latest.getCreateTime().getTime() < resendIntervalSeconds * 1000L)
        {
            throw new ServiceException("验证码已发送，请 " + resendIntervalSeconds + " 秒后再试");
        }

        String code = String.format(Locale.ROOT, "%06d", 100000 + RANDOM.nextInt(900000));
        PasswordResetCode record = new PasswordResetCode();
        record.setPhone(phone);
        record.setCodeHash(hash(phone, code));
        record.setExpireTime(DateUtils.addSeconds(now, codeExpireSeconds));
        record.setRequestIp(StringUtils.substring(ip, 0, 128));
        record.setCreateTime(now);

        // 旧验证码先作废，避免同时存在多个有效码
        passwordResetCodeMapper.invalidateActive(phone);
        passwordResetCodeMapper.insertCode(record);

        try
        {
            passwordResetCodeSender.send(phone, code);
        }
        catch (Exception e)
        {
            // 发送失败就把刚写入的码作废，避免用户拿到一个“已发送但收不到”的假状态
            passwordResetCodeMapper.invalidateActive(phone);
            log.error("发送忘记密码验证码失败，phone={}", phone, e);
            throw new ServiceException("验证码发送失败，请稍后重试");
        }
        return code;
    }

    /**
     * 验证码 + 新密码重置
     *
     * @param phone           手机号
     * @param code            验证码
     * @param newPassword     新密码
     * @param confirmPassword 确认新密码
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(String phone, String code, String newPassword, String confirmPassword)
    {
        phone = StringUtils.trim(phone);
        checkPhone(phone);
        if (StringUtils.isEmpty(code) || !code.matches("\\d{6}"))
        {
            throw new ServiceException("请输入 6 位数字验证码");
        }
        checkPassword(newPassword, confirmPassword);

        SysUser user = userService.selectUserByPhoneNumber(phone);
        if (user == null || !UserConstants.NORMAL.equals(user.getStatus())
                || !UserConstants.NORMAL.equals(user.getDelFlag()))
        {
            throw new ServiceException("手机号或验证码错误");
        }

        PasswordResetCode record = passwordResetCodeMapper.selectLatestActive(phone);
        if (record == null)
        {
            throw new ServiceException("验证码已失效，请重新获取");
        }
        int attempts = record.getAttempts() == null ? 0 : record.getAttempts();
        if (attempts >= maxAttempts)
        {
            passwordResetCodeMapper.markUsed(record.getId());
            throw new ServiceException("验证码错误次数过多，请重新获取");
        }
        if (!hash(phone, code).equals(record.getCodeHash()))
        {
            passwordResetCodeMapper.incrementAttempts(record.getId());
            if (attempts + 1 >= maxAttempts)
            {
                passwordResetCodeMapper.markUsed(record.getId());
                throw new ServiceException("验证码错误次数过多，请重新获取");
            }
            throw new ServiceException("验证码错误");
        }
        if (passwordService.matches(user, newPassword))
        {
            throw new ServiceException("新密码不能与旧密码相同");
        }

        // 条件更新：并发请求只有一个能成功消费验证码
        if (passwordResetCodeMapper.markUsed(record.getId()) == 0)
        {
            throw new ServiceException("验证码已使用，请重新获取");
        }

        user.setSalt(ShiroUtils.randomSalt());
        user.setPassword(passwordService.encryptPassword(user.getLoginName(), newPassword, user.getSalt()));
        if (!userPasswordChangeService.resetUserPwdAndRevokeTokens(user))
        {
            throw new ServiceException("密码重置失败，请稍后重试");
        }
        // 清掉旧密码输错造成的锁定状态，避免重置成功后仍被锁
        passwordService.clearLoginRecordCache(user.getLoginName());
    }

    private void checkPhone(String phone)
    {
        if (StringUtils.isEmpty(phone))
        {
            throw new ServiceException("手机号不能为空");
        }
        if (!phone.matches(UserConstants.MOBILE_PHONE_NUMBER_PATTERN))
        {
            throw new ServiceException("手机号格式不正确");
        }
    }

    private void checkPassword(String newPassword, String confirmPassword)
    {
        if (StringUtils.isEmpty(newPassword))
        {
            throw new ServiceException("新密码不能为空");
        }
        if (newPassword.length() < UserConstants.PASSWORD_MIN_LENGTH
                || newPassword.length() > UserConstants.PASSWORD_MAX_LENGTH)
        {
            throw new ServiceException("新密码长度必须在 5 到 20 位之间");
        }
        if (!StringUtils.equals(newPassword, confirmPassword))
        {
            throw new ServiceException("两次输入的新密码不一致");
        }
    }

    /**
     * 验证码摘要：手机号 + 验证码 + 服务端密钥
     *
     * 数据库不存明文验证码，即使表被读走也不能直接拿去重置密码。
     */
    private String hash(String phone, String code)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((phone + ":" + code + ":" + hashSecret)
                    .getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", e);
        }
    }
}
