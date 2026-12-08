package com.ruoyi.web.controller.api;

import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.web.service.PasswordResetService;

/**
 * 忘记密码 接口 v1（匿名，给小程序 / H5 / App 用）
 *
 * 不能只凭手机号直接改密。标准流程是：
 *   1. POST /api/v1/password/forgot/code  申请 6 位验证码；
 *   2. POST /api/v1/password/forgot/reset 提交手机号 + 验证码 + 新密码。
 *
 * 验证码默认只写服务端日志（项目尚未接短信服务商），
 * 联调时可把 app.password-reset.dev-return-code 设为 true，让接口额外返回 devCode；
 * 上线前必须接真实短信通道并保持该开关为 false。
 *
 * 出口在 /api/v1/** 下：ShiroConfig 整体放行，ApiTokenFilter 的白名单放行这两个路径。
 *
 * @author edu
 */
@RestController
@RequestMapping("/api/v1/password")
public class ApiV1PasswordForgotController extends BaseController
{
    @Autowired
    private PasswordResetService passwordResetService;

    /** 是否在响应里返回联调验证码，默认关闭 */
    @Value("${app.password-reset.dev-return-code:false}")
    private boolean devReturnCode;

    /** 验证码有效期（秒），用于前端倒计时 */
    @Value("${app.password-reset.code-expire-seconds:600}")
    private int codeExpireSeconds;

    /**
     * 申请忘记密码验证码（表单）
     *
     * @param phone 手机号
     */
    @PostMapping("/forgot/code")
    public AjaxResult sendCode(String phone, HttpServletRequest request)
    {
        return doSendCode(phone, request);
    }

    /**
     * 申请忘记密码验证码（JSON）
     *
     * @param body 请求体，字段：phone
     */
    @PostMapping(value = "/forgot/code", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult sendCodeJson(@RequestBody Map<String, String> body, HttpServletRequest request)
    {
        return doSendCode(body == null ? null : body.get("phone"), request);
    }

    /**
     * 验证码重置密码（表单）
     *
     * @param phone           手机号
     * @param code            6 位验证码
     * @param newPassword     新密码（5~20 位）
     * @param confirmPassword 确认新密码
     */
    @PostMapping("/forgot/reset")
    public AjaxResult resetPassword(String phone, String code, String newPassword, String confirmPassword)
    {
        try
        {
            passwordResetService.resetPassword(phone, code, newPassword, confirmPassword);
            AjaxResult ajax = success("密码重置成功，请重新登录");
            ajax.put("reLoginRequired", true);
            return ajax;
        }
        catch (ServiceException e)
        {
            return error(e.getMessage());
        }
    }

    /**
     * 验证码重置密码（JSON）
     *
     * @param body 请求体，字段：phone、code、newPassword、confirmPassword
     */
    @PostMapping(value = "/forgot/reset", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AjaxResult resetPasswordJson(@RequestBody Map<String, String> body)
    {
        if (body == null)
        {
            return error("请求体不能为空");
        }
        return resetPassword(body.get("phone"), body.get("code"),
                body.get("newPassword"), body.get("confirmPassword"));
    }

    private AjaxResult doSendCode(String phone, HttpServletRequest request)
    {
        try
        {
            String code = passwordResetService.sendCode(phone, request == null ? null : request.getRemoteAddr());
            // 统一模糊提示：手机号未注册时也返回同样的成功文案，避免枚举用户
            AjaxResult ajax = success("如果手机号已注册，验证码已发送");
            ajax.put("expireIn", codeExpireSeconds);
            if (devReturnCode && StringUtils.isNotEmpty(code))
            {
                ajax.put("devCode", code);
            }
            return ajax;
        }
        catch (ServiceException e)
        {
            return error(e.getMessage());
        }
    }
}
