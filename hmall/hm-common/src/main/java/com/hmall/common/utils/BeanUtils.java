package com.hmall.common.utils;

import cn.hutool.core.bean.BeanUtil;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Bean 拷贝工具（基于 Hutool）
 */
public class BeanUtils {

    public static <T> T copyBean(Object source, Class<T> target) {
        if (source == null) {
            return null;
        }
        return BeanUtil.toBean(source, target);
    }

    public static <T> List<T> copyList(Collection<?> source, Class<T> target) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        return BeanUtil.copyToList(source, target);
    }
}
