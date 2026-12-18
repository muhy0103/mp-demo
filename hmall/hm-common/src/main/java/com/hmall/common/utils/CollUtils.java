package com.hmall.common.utils;

import cn.hutool.core.collection.CollUtil;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 集合工具（对 Hutool 的简单封装）
 */
public class CollUtils {

    public static boolean isEmpty(Collection<?> collection) {
        return collection == null || collection.isEmpty();
    }

    public static boolean isNotEmpty(Collection<?> collection) {
        return !isEmpty(collection);
    }

    public static <T> List<T> emptyList() {
        return Collections.emptyList();
    }

    public static <T> Set<T> emptySet() {
        return Collections.emptySet();
    }

    /**
     * 以 conjunction 为分隔符，把集合拼接为字符串
     * 例如：[1,2,3] + "," -> "1,2,3"
     */
    public static <T> String join(Collection<T> collection, CharSequence conjunction) {
        if (isEmpty(collection)) {
            return null;
        }
        return CollUtil.join(collection, conjunction);
    }
}
