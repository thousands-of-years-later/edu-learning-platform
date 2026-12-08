package com.ruoyi.web.domain;

import java.util.Date;

/**
 * 忘记密码验证码
 *
 * 只落库验证码摘要，不存明文；验证码一次性使用，过期或连续输错后失效。
 *
 * @author edu
 */
public class PasswordResetCode
{
    /** 主键 */
    private Long id;

    /** 手机号 */
    private String phone;

    /** 验证码摘要（SHA-256） */
    private String codeHash;

    /** 过期时间 */
    private Date expireTime;

    /** 是否已使用（0未使用 1已使用） */
    private Integer used;

    /** 已输错次数 */
    private Integer attempts;

    /** 请求 IP */
    private String requestIp;

    /** 创建时间 */
    private Date createTime;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getPhone()
    {
        return phone;
    }

    public void setPhone(String phone)
    {
        this.phone = phone;
    }

    public String getCodeHash()
    {
        return codeHash;
    }

    public void setCodeHash(String codeHash)
    {
        this.codeHash = codeHash;
    }

    public Date getExpireTime()
    {
        return expireTime;
    }

    public void setExpireTime(Date expireTime)
    {
        this.expireTime = expireTime;
    }

    public Integer getUsed()
    {
        return used;
    }

    public void setUsed(Integer used)
    {
        this.used = used;
    }

    public Integer getAttempts()
    {
        return attempts;
    }

    public void setAttempts(Integer attempts)
    {
        this.attempts = attempts;
    }

    public String getRequestIp()
    {
        return requestIp;
    }

    public void setRequestIp(String requestIp)
    {
        this.requestIp = requestIp;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }
}
