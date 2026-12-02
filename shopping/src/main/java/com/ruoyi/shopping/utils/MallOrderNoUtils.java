package com.ruoyi.shopping.utils;

import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 付费商城订单号生成器。
 *
 * 格式：C + yyyyMMddHHmmss + 6 位随机数字，总长 21。
 * 唯一性最终由 learning_shop_order.uk_shop_order_no 保证。
 */
public final class MallOrderNoUtils
{
    private static final SecureRandom RANDOM = new SecureRandom();

    private MallOrderNoUtils()
    {
    }

    public static String generate()
    {
        String time = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return "C" + time + String.format("%06d", RANDOM.nextInt(1000000));
    }
}
