package com.ruoyi.user.utils;

import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;

/** 用户资金流水号：F + 时间 + 6 位随机数。 */
public final class UserFlowNoUtils
{
    private static final SecureRandom RANDOM = new SecureRandom();

    private UserFlowNoUtils() { }

    public static String generate()
    {
        String time = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return "F" + time + String.format("%06d", RANDOM.nextInt(1000000));
    }
}
